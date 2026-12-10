package com.arusuvai.service;

import com.arusuvai.dto.MenuDtos;
import com.arusuvai.entity.FoodCategory;
import com.arusuvai.entity.MenuItem;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.exception.BadRequestException;
import com.arusuvai.exception.ConflictException;
import com.arusuvai.exception.ForbiddenException;
import com.arusuvai.exception.ResourceNotFoundException;
import com.arusuvai.repository.FoodCategoryRepository;
import com.arusuvai.repository.MenuItemRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.arusuvai.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MenuService {

    private final MenuItemRepository menuItemRepository;
    private final FoodCategoryRepository categoryRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantService restaurantService;
    private final DtoMapper mapper;

    public MenuService(MenuItemRepository menuItemRepository, FoodCategoryRepository categoryRepository,
                       RestaurantRepository restaurantRepository, RestaurantService restaurantService,
                       DtoMapper mapper) {
        this.menuItemRepository = menuItemRepository;
        this.categoryRepository = categoryRepository;
        this.restaurantRepository = restaurantRepository;
        this.restaurantService = restaurantService;
        this.mapper = mapper;
    }

    /** Public menu: only categories that contain at least one item. */
    @Transactional(readOnly = true)
    public List<MenuDtos.CategoryDto> publicMenu(Long restaurantId) {
        restaurantRepository.findByIdAndActiveTrue(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        return buildMenu(restaurantId, false);
    }

    /** Owner view: also lists empty categories so they can be filled or deleted. */
    @Transactional(readOnly = true)
    public List<MenuDtos.CategoryDto> ownerMenu(Long restaurantId) {
        return buildMenu(restaurantId, true);
    }

    @Transactional
    public MenuDtos.ItemDto create(AuthUser auth, MenuDtos.ItemRequest req) {
        Restaurant restaurant = resolveRestaurant(auth, req.restaurantId());
        FoodCategory category = categoryRepository.findByIdAndRestaurantId(req.categoryId(), restaurant.getId())
                .orElseThrow(() -> new BadRequestException("Category does not belong to this restaurant"));
        MenuItem item = new MenuItem();
        item.setRestaurant(restaurant);
        apply(item, req, category);
        return mapper.toItem(menuItemRepository.save(item));
    }

    @Transactional
    public MenuDtos.ItemDto update(AuthUser auth, Long id, MenuDtos.ItemRequest req) {
        MenuItem item = loadManageable(auth, id);
        FoodCategory category = categoryRepository.findByIdAndRestaurantId(req.categoryId(), item.getRestaurant().getId())
                .orElseThrow(() -> new BadRequestException("Category does not belong to this restaurant"));
        apply(item, req, category);
        return mapper.toItem(menuItemRepository.save(item));
    }

    @Transactional
    public void delete(AuthUser auth, Long id) {
        menuItemRepository.delete(loadManageable(auth, id));
    }

    // ------------------------------------------------------------------ categories (owner)

    @Transactional
    public MenuDtos.CategoryDto createCategory(AuthUser auth, MenuDtos.CategoryRequest req) {
        Restaurant restaurant = restaurantService.requireOwnRestaurant(auth);
        String name = req.name().trim();
        if (categoryRepository.existsByRestaurantIdAndNameIgnoreCase(restaurant.getId(), name)) {
            throw new ConflictException("A category named '" + name + "' already exists");
        }
        FoodCategory category = new FoodCategory();
        category.setRestaurant(restaurant);
        category.setName(name);
        category = categoryRepository.save(category);
        return new MenuDtos.CategoryDto(category.getId(), category.getName(), List.of());
    }

    @Transactional
    public MenuDtos.CategoryDto renameCategory(AuthUser auth, Long id, MenuDtos.CategoryRequest req) {
        FoodCategory category = loadOwnCategory(auth, id);
        String name = req.name().trim();
        if (!category.getName().equalsIgnoreCase(name)
                && categoryRepository.existsByRestaurantIdAndNameIgnoreCase(category.getRestaurant().getId(), name)) {
            throw new ConflictException("A category named '" + name + "' already exists");
        }
        category.setName(name);
        category = categoryRepository.save(category);
        return new MenuDtos.CategoryDto(category.getId(), category.getName(), List.of());
    }

    @Transactional
    public void deleteCategory(AuthUser auth, Long id) {
        FoodCategory category = loadOwnCategory(auth, id);
        if (menuItemRepository.countByCategoryId(id) > 0) {
            throw new ConflictException("This category still has menu items. Move or delete them first.");
        }
        categoryRepository.delete(category);
    }

    // ------------------------------------------------------------------ internals

    private List<MenuDtos.CategoryDto> buildMenu(Long restaurantId, boolean includeEmpty) {
        Map<Long, List<MenuDtos.ItemDto>> itemsByCategory = menuItemRepository.findByRestaurantWithCategory(restaurantId)
                .stream()
                .map(mapper::toItem)
                .collect(Collectors.groupingBy(MenuDtos.ItemDto::categoryId));
        List<MenuDtos.CategoryDto> menu = new ArrayList<>();
        for (FoodCategory category : categoryRepository.findByRestaurantIdOrderByNameAsc(restaurantId)) {
            List<MenuDtos.ItemDto> items = itemsByCategory.getOrDefault(category.getId(), List.of());
            if (includeEmpty || !items.isEmpty()) {
                menu.add(new MenuDtos.CategoryDto(category.getId(), category.getName(), items));
            }
        }
        menu.sort((a, b) -> Integer.compare(categoryRank(a.name()), categoryRank(b.name())));
        return menu;
    }

    /** Keeps the conventional menu order (Starters first, Desserts/Beverages last). */
    private static int categoryRank(String name) {
        int index = RestaurantService.DEFAULT_CATEGORIES.indexOf(name);
        if (index >= 0) {
            return index;
        }
        return name.toLowerCase(Locale.ROOT).contains("dessert") ? 90 : 50;
    }

    private Restaurant resolveRestaurant(AuthUser auth, Long requestedRestaurantId) {
        if (auth.isAdmin()) {
            if (requestedRestaurantId == null) {
                throw new BadRequestException("restaurantId is required");
            }
            return restaurantRepository.findById(requestedRestaurantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Restaurant not found"));
        }
        return restaurantService.requireOwnRestaurant(auth);
    }

    private MenuItem loadManageable(AuthUser auth, Long id) {
        MenuItem item = menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found"));
        if (!auth.isAdmin() && !item.getRestaurant().getOwner().getId().equals(auth.id())) {
            throw new ForbiddenException("You can only manage your own restaurant's menu");
        }
        return item;
    }

    private FoodCategory loadOwnCategory(AuthUser auth, Long id) {
        FoodCategory category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (!category.getRestaurant().getOwner().getId().equals(auth.id())) {
            throw new ForbiddenException("You can only manage your own restaurant's categories");
        }
        return category;
    }

    private void apply(MenuItem item, MenuDtos.ItemRequest req, FoodCategory category) {
        item.setCategory(category);
        item.setName(req.name().trim());
        item.setDescription(blankToNull(req.description()));
        item.setImageUrl(ImageUrls.validateOrNull(req.imageUrl()));
        item.setPrice(req.price());
        item.setAvailable(req.available() == null || req.available());
        item.setPopular(req.popular() != null && req.popular());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
