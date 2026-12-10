package com.arusuvai.service;

import com.arusuvai.dto.ReservationDtos;
import com.arusuvai.dto.RestaurantDtos;
import com.arusuvai.entity.DiningTable;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RestaurantImage;
import com.arusuvai.entity.RestaurantOpeningHour;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ConflictException;
import com.arusuvai.exception.ForbiddenException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.OpeningHourRepository;
import com.arusuvai.repository.RestaurantImageRepository;
import com.arusuvai.security.AuthUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Everything an owner edits on their restaurant: opening hours, images and tables. */
@Service
public class ManagementService {

    private static final int MAX_IMAGES = 10;

    private final RestaurantService restaurantService;
    private final OpeningHourRepository hourRepository;
    private final RestaurantImageRepository imageRepository;
    private final DiningTableRepository tableRepository;
    private final DtoMapper mapper;

    public ManagementService(RestaurantService restaurantService, OpeningHourRepository hourRepository,
                             RestaurantImageRepository imageRepository, DiningTableRepository tableRepository,
                             DtoMapper mapper) {
        this.restaurantService = restaurantService;
        this.hourRepository = hourRepository;
        this.imageRepository = imageRepository;
        this.tableRepository = tableRepository;
        this.mapper = mapper;
    }

    // ================================================================== opening hours

    @Transactional
    public List<RestaurantDtos.OpeningHourDto> saveHours(AuthUser auth, RestaurantDtos.HoursRequest req) {
        Restaurant restaurant = restaurantService.requireOwnRestaurant(auth);

        Set<DayOfWeek> seen = EnumSet.noneOf(DayOfWeek.class);
        for (RestaurantDtos.OpeningHourDto h : req.hours()) {
            if (!seen.add(h.dayOfWeek())) {
                throw new BadRequestException("Duplicate entry for " + h.dayOfWeek());
            }
            if (!h.closed()) {
                if (h.openTime() == null || h.closeTime() == null) {
                    throw new BadRequestException("Opening and closing time are required for " + h.dayOfWeek());
                }
                if (!h.closeTime().isAfter(h.openTime())) {
                    throw new BadRequestException("Closing time must be after opening time for " + h.dayOfWeek());
                }
            }
        }

        for (RestaurantDtos.OpeningHourDto h : req.hours()) {
            RestaurantOpeningHour entity = hourRepository
                    .findByRestaurantIdAndDayOfWeek(restaurant.getId(), h.dayOfWeek())
                    .orElseGet(() -> {
                        RestaurantOpeningHour created = new RestaurantOpeningHour();
                        created.setRestaurant(restaurant);
                        created.setDayOfWeek(h.dayOfWeek());
                        return created;
                    });
            entity.setClosed(h.closed());
            entity.setOpenTime(h.closed() ? null : h.openTime());
            entity.setCloseTime(h.closed() ? null : h.closeTime());
            hourRepository.save(entity);
        }
        return hourRepository.findByRestaurantId(restaurant.getId()).stream()
                .sorted((a, b) -> a.getDayOfWeek().compareTo(b.getDayOfWeek()))
                .map(mapper::toHour)
                .toList();
    }

    // ================================================================== images

    @Transactional
    public RestaurantDtos.ImageDto addImage(AuthUser auth, RestaurantDtos.ImageRequest req) {
        Restaurant restaurant = restaurantService.requireOwnRestaurant(auth);
        String url = ImageUrls.validateOrNull(req.url());
        if (url == null) {
            throw new BadRequestException("Image URL is required");
        }
        if (imageRepository.countByRestaurantId(restaurant.getId()) >= MAX_IMAGES) {
            throw new BadRequestException("A restaurant can have at most " + MAX_IMAGES + " images");
        }
        List<RestaurantImage> existing = imageRepository
                .findByRestaurantIdOrderByPrimaryImageDescIdAsc(restaurant.getId());
        boolean makePrimary = existing.isEmpty() || Boolean.TRUE.equals(req.primary());
        if (makePrimary) {
            existing.forEach(i -> i.setPrimaryImage(false));
            imageRepository.saveAll(existing);
        }
        RestaurantImage image = new RestaurantImage();
        image.setRestaurant(restaurant);
        image.setUrl(url);
        image.setPrimaryImage(makePrimary);
        return mapper.toImage(imageRepository.save(image));
    }

    @Transactional
    public void deleteImage(AuthUser auth, Long imageId) {
        RestaurantImage image = loadOwnImage(auth, imageId);
        Long restaurantId = image.getRestaurant().getId();
        boolean wasPrimary = image.isPrimaryImage();
        imageRepository.delete(image);
        imageRepository.flush();
        if (wasPrimary) {
            imageRepository.findByRestaurantIdOrderByPrimaryImageDescIdAsc(restaurantId).stream().findFirst()
                    .ifPresent(first -> {
                        first.setPrimaryImage(true);
                        imageRepository.save(first);
                    });
        }
    }

    @Transactional
    public RestaurantDtos.ImageDto makePrimary(AuthUser auth, Long imageId) {
        RestaurantImage chosen = loadOwnImage(auth, imageId);
        List<RestaurantImage> all = imageRepository
                .findByRestaurantIdOrderByPrimaryImageDescIdAsc(chosen.getRestaurant().getId());
        for (RestaurantImage image : all) {
            image.setPrimaryImage(image.getId().equals(chosen.getId()));
        }
        imageRepository.saveAll(all);
        return mapper.toImage(chosen);
    }

    private RestaurantImage loadOwnImage(AuthUser auth, Long imageId) {
        RestaurantImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        if (!image.getRestaurant().getOwner().getId().equals(auth.id())) {
            throw new ForbiddenException("You can only manage your own restaurant's images");
        }
        return image;
    }

    // ================================================================== tables

    @Transactional(readOnly = true)
    public List<ReservationDtos.TableDto> listTables(AuthUser auth) {
        Restaurant restaurant = restaurantService.requireOwnRestaurant(auth);
        return tableRepository.findByRestaurantIdOrderByLabelAsc(restaurant.getId()).stream()
                .map(mapper::toTable).toList();
    }

    @Transactional
    public ReservationDtos.TableDto createTable(AuthUser auth, ReservationDtos.TableRequest req) {
        Restaurant restaurant = restaurantService.requireOwnRestaurant(auth);
        String label = req.label().trim();
        if (tableRepository.existsByRestaurantIdAndLabelIgnoreCase(restaurant.getId(), label)) {
            throw new ConflictException("A table named '" + label + "' already exists");
        }
        DiningTable table = new DiningTable();
        table.setRestaurant(restaurant);
        table.setLabel(label);
        table.setCapacity(req.capacity());
        table.setActive(req.active() == null || req.active());
        return mapper.toTable(tableRepository.save(table));
    }

    @Transactional
    public ReservationDtos.TableDto updateTable(AuthUser auth, Long id, ReservationDtos.TableRequest req) {
        DiningTable table = loadOwnTable(auth, id);
        String label = req.label().trim();
        if (!table.getLabel().equalsIgnoreCase(label)
                && tableRepository.existsByRestaurantIdAndLabelIgnoreCase(table.getRestaurant().getId(), label)) {
            throw new ConflictException("A table named '" + label + "' already exists");
        }
        table.setLabel(label);
        table.setCapacity(req.capacity());
        if (req.active() != null) {
            table.setActive(req.active());
        }
        return mapper.toTable(tableRepository.save(table));
    }

    /**
     * A table that has reservations cannot be deleted (history would be lost) - deactivate it instead.
     * Deactivated tables are never offered to customers.
     */
    @Transactional
    public void deleteTable(AuthUser auth, Long id) {
        DiningTable table = loadOwnTable(auth, id);
        try {
            tableRepository.delete(table);
            tableRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("This table has reservations and cannot be deleted. Deactivate it instead.");
        }
    }

    private DiningTable loadOwnTable(AuthUser auth, Long id) {
        DiningTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Table not found"));
        if (!table.getRestaurant().getOwner().getId().equals(auth.id())) {
            throw new ForbiddenException("You can only manage your own restaurant's tables");
        }
        return table;
    }
}
