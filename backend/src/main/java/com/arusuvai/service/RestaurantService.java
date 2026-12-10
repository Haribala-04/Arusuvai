package com.arusuvai.service;

import com.arusuvai.config.AppProperties;
import com.arusuvai.dto.CommonDtos.PageResponse;
import com.arusuvai.dto.MenuDtos;
import com.arusuvai.dto.RestaurantDtos;
import com.arusuvai.entity.FoodCategory;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RestaurantImage;
import com.arusuvai.entity.RestaurantOpeningHour;
import com.arusuvai.entity.RoleName;
import com.arusuvai.entity.User;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ConflictException;
import com.arusuvai.exception.ForbiddenException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.FoodCategoryRepository;
import com.arusuvai.repository.MenuItemRepository;
import com.arusuvai.repository.OpeningHourRepository;
import com.arusuvai.repository.ReservationRepository;
import com.arusuvai.repository.RestaurantImageRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.arusuvai.repository.UserRepository;
import com.arusuvai.security.AuthUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RestaurantService {

    /** Categories every new restaurant starts with (owners can rename/delete/add their own). */
    public static final List<String> DEFAULT_CATEGORIES = List.of(
            "Starters", "Main Course", "Biryani", "South Indian", "North Indian", "Desserts", "Beverages");

    private final RestaurantRepository restaurantRepository;
    private final RestaurantImageRepository imageRepository;
    private final OpeningHourRepository hourRepository;
    private final FoodCategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final DiningTableRepository tableRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final DtoMapper mapper;
    private final AppProperties props;

    public RestaurantService(RestaurantRepository restaurantRepository,
                             RestaurantImageRepository imageRepository,
                             OpeningHourRepository hourRepository,
                             FoodCategoryRepository categoryRepository,
                             MenuItemRepository menuItemRepository,
                             DiningTableRepository tableRepository,
                             ReservationRepository reservationRepository,
                             UserRepository userRepository,
                             DtoMapper mapper, AppProperties props) {
        this.restaurantRepository = restaurantRepository;
        this.imageRepository = imageRepository;
        this.hourRepository = hourRepository;
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.props = props;
    }

    // ================================================================== public discovery

    @Transactional(readOnly = true)
    public PageResponse<RestaurantDtos.Summary> search(String q, String location, String cuisine,
                                                       Integer minPrice, Integer maxPrice, String sort,
                                                       int page, int size) {
        int lo = minPrice == null ? 1 : Math.max(1, Math.min(4, minPrice));
        int hi = maxPrice == null ? 4 : Math.max(1, Math.min(4, maxPrice));
        if (lo > hi) {
            int tmp = lo;
            lo = hi;
            hi = tmp;
        }
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(50, size)), sortFor(sort));
        Page<Restaurant> result = restaurantRepository.search(
                like(q), like(location), like(cuisine), lo, hi, pageable);
        Map<Long, RestaurantDtos.Summary> byId = summarise(result.getContent()).stream()
                .collect(Collectors.toMap(RestaurantDtos.Summary::id, s -> s));
        return PageResponse.from(result, r -> byId.get(r.getId()));
    }

    @Transactional(readOnly = true)
    public RestaurantDtos.Detail getPublicDetail(Long id) {
        Restaurant restaurant = restaurantRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        return detail(restaurant);
    }

    /** Admin view: returns the restaurant whether or not it is active. */
    @Transactional(readOnly = true)
    public RestaurantDtos.Detail getAnyDetail(Long id) {
        Restaurant restaurant = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        return detail(restaurant);
    }

    @Transactional(readOnly = true)
    public RestaurantDtos.Filters filters() {
        return new RestaurantDtos.Filters(
                cuisineCounts().stream().map(RestaurantDtos.CuisineCount::name).toList(),
                restaurantRepository.findActiveCities());
    }

    @Transactional(readOnly = true)
    public RestaurantDtos.HomeResponse home() {
        List<RestaurantDtos.Summary> featured = summarise(restaurantRepository.findTop6ByActiveTrueOrderByRatingDescNameAsc());
        List<MenuDtos.PopularDish> dishes = menuItemRepository.findPopularDishes(PageRequest.of(0, 8)).stream()
                .map(mapper::toPopularDish).toList();
        return new RestaurantDtos.HomeResponse(featured, dishes, cuisineCounts(), restaurantRepository.countByActiveTrue());
    }

    // ================================================================== create / update / delete

    @Transactional
    public RestaurantDtos.Detail create(AuthUser auth, RestaurantDtos.Request req) {
        User owner;
        if (auth.isAdmin()) {
            if (req.ownerId() == null) {
                throw new BadRequestException("Please select the owner account for this restaurant");
            }
            owner = userRepository.findById(req.ownerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Owner account not found"));
            if (owner.getRole().getName() != RoleName.ROLE_OWNER) {
                throw new BadRequestException("The selected user is not a restaurant owner");
            }
        } else {
            owner = userRepository.findById(auth.id())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        }
        if (restaurantRepository.existsByOwnerId(owner.getId())) {
            throw new ConflictException("This owner already has a restaurant");
        }

        Restaurant restaurant = new Restaurant();
        apply(restaurant, req, auth.isAdmin());
        restaurant.setOwner(owner);
        // restaurants added by owners wait for admin approval; admin-created ones go live immediately
        restaurant.setActive(auth.isAdmin());
        restaurant = restaurantRepository.save(restaurant);

        for (DayOfWeek day : DayOfWeek.values()) {
            RestaurantOpeningHour hour = new RestaurantOpeningHour();
            hour.setRestaurant(restaurant);
            hour.setDayOfWeek(day);
            hour.setOpenTime(LocalTime.of(11, 0));
            hour.setCloseTime(LocalTime.of(22, 0));
            hour.setClosed(false);
            hourRepository.save(hour);
        }
        for (String name : DEFAULT_CATEGORIES) {
            FoodCategory category = new FoodCategory();
            category.setRestaurant(restaurant);
            category.setName(name);
            categoryRepository.save(category);
        }
        return detail(restaurant);
    }

    @Transactional
    public RestaurantDtos.Detail update(AuthUser auth, Long id, RestaurantDtos.Request req) {
        Restaurant restaurant = requireManageable(auth, id);
        apply(restaurant, req, auth.isAdmin());
        return detail(restaurantRepository.save(restaurant));
    }

    /** Admin only (enforced in SecurityConfig). Removes the restaurant with its menu, tables and reservations. */
    @Transactional
    public void delete(Long id) {
        Restaurant restaurant = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        reservationRepository.deleteAllByRestaurant(id);
        menuItemRepository.deleteAllByRestaurant(id);
        categoryRepository.deleteAllByRestaurant(id);
        tableRepository.deleteAllByRestaurant(id);
        imageRepository.deleteAllByRestaurant(id);
        hourRepository.deleteAllByRestaurant(id);
        restaurantRepository.delete(restaurant);
    }

    @Transactional
    public RestaurantDtos.AdminRow setActive(Long id, boolean active) {
        Restaurant restaurant = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        restaurant.setActive(active);
        return toAdminRow(restaurantRepository.save(restaurant));
    }

    // ================================================================== admin listing

    @Transactional(readOnly = true)
    public PageResponse<RestaurantDtos.AdminRow> adminList(String q, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.max(1, Math.min(100, size)),
                Sort.by("createdAt").descending());
        Page<Restaurant> result = restaurantRepository.adminSearch(like(q), pageable);
        return PageResponse.from(result, this::toAdminRow);
    }

    public RestaurantDtos.AdminRow toAdminRow(Restaurant r) {
        return new RestaurantDtos.AdminRow(r.getId(), r.getName(), r.getCity(), r.getCuisine(), r.getPriceLevel(),
                r.getRating(), r.isActive(), r.getOwner().getFullName(), r.getOwner().getEmail(),
                tableRepository.countByRestaurantId(r.getId()), reservationRepository.countByRestaurantId(r.getId()));
    }

    // ================================================================== helpers shared with other services

    /** Owners can manage only their own restaurant; admins can manage any. */
    @Transactional(readOnly = true)
    public Restaurant requireManageable(AuthUser auth, Long restaurantId) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        if (!auth.isAdmin() && !restaurant.getOwner().getId().equals(auth.id())) {
            throw new ForbiddenException("You can only manage your own restaurant");
        }
        return restaurant;
    }

    /** The restaurant that belongs to the calling owner. */
    @Transactional(readOnly = true)
    public Restaurant requireOwnRestaurant(AuthUser auth) {
        return restaurantRepository.findByOwnerId(auth.id())
                .orElseThrow(() -> new ResourceNotFoundException("You have not added your restaurant yet"));
    }

    @Transactional(readOnly = true)
    public RestaurantDtos.Detail detail(Restaurant restaurant) {
        return mapper.toDetail(restaurant,
                imageRepository.findByRestaurantIdOrderByPrimaryImageDescIdAsc(restaurant.getId()),
                hourRepository.findByRestaurantId(restaurant.getId()));
    }

    // ================================================================== internals

    private List<RestaurantDtos.Summary> summarise(Collection<Restaurant> restaurants) {
        if (restaurants.isEmpty()) {
            return List.of();
        }
        List<Long> ids = restaurants.stream().map(Restaurant::getId).toList();

        Map<Long, String> imageByRestaurant = new HashMap<>();
        imageRepository.findByRestaurantIdIn(ids).stream()
                .sorted(Comparator.comparing(RestaurantImage::isPrimaryImage).reversed()
                        .thenComparing(RestaurantImage::getId))
                .forEach(img -> imageByRestaurant.putIfAbsent(img.getRestaurant().getId(), img.getUrl()));

        Map<Long, List<RestaurantOpeningHour>> hoursByRestaurant = hourRepository.findByRestaurantIdIn(ids).stream()
                .collect(Collectors.groupingBy(h -> h.getRestaurant().getId()));

        return restaurants.stream()
                .map(r -> mapper.toSummary(r, imageByRestaurant.get(r.getId()),
                        hoursByRestaurant.getOrDefault(r.getId(), List.of())))
                .toList();
    }

    private List<RestaurantDtos.CuisineCount> cuisineCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String cuisines : restaurantRepository.findActiveCuisines()) {
            Arrays.stream(cuisines.split(","))
                    .map(String::trim)
                    .filter(c -> !c.isEmpty())
                    .forEach(c -> counts.merge(c, 1L, Long::sum));
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(e -> new RestaurantDtos.CuisineCount(e.getKey(), e.getValue()))
                .toList();
    }

    private void apply(Restaurant r, RestaurantDtos.Request req, boolean admin) {
        r.setName(req.name().trim());
        r.setDescription(blankToNull(req.description()));
        r.setAddress(req.address().trim());
        r.setCity(req.city().trim());
        r.setCuisine(req.cuisine().trim());
        r.setPriceLevel(req.priceLevel());
        r.setPhone(blankToNull(req.phone()));
        r.setEmail(blankToNull(req.email()));
        r.setFacilities(mapper.joinFacilities(req.facilities()));
        r.setReservationDurationMinutes(req.reservationDurationMinutes() != null
                ? req.reservationDurationMinutes() : props.getReservation().getDefaultDurationMinutes());
        r.setSlotIntervalMinutes(req.slotIntervalMinutes() != null
                ? req.slotIntervalMinutes() : props.getReservation().getDefaultSlotIntervalMinutes());
        if (admin && req.rating() != null) {
            r.setRating(Math.round(req.rating() * 10.0) / 10.0);
        }
    }

    private static Sort sortFor(String sort) {
        String key = sort == null ? "rating" : sort;
        return switch (key) {
            case "price_low" -> Sort.by("priceLevel").ascending().and(Sort.by("rating").descending());
            case "price_high" -> Sort.by("priceLevel").descending().and(Sort.by("rating").descending());
            case "name" -> Sort.by("name").ascending();
            case "newest" -> Sort.by("createdAt").descending();
            default -> Sort.by("rating").descending().and(Sort.by("name").ascending());
        };
    }

    /** Builds a lower-case "%term%" pattern; blank input matches everything. */
    private static String like(String value) {
        if (value == null || value.isBlank()) {
            return "%";
        }
        return "%" + value.trim().toLowerCase() + "%";
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
