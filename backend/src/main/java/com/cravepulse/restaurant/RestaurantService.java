package com.cravepulse.restaurant;

import com.cravepulse.auth.User;
import com.cravepulse.auth.UserRepository;
import com.cravepulse.common.ApiException;
import com.cravepulse.common.PagedResponse;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorageService;

    public RestaurantService(
            RestaurantRepository restaurantRepository,
            CategoryRepository categoryRepository,
            MenuItemRepository menuItemRepository,
            UserRepository userRepository,
            ImageStorageService imageStorageService) {
        this.restaurantRepository = restaurantRepository;
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.userRepository = userRepository;
        this.imageStorageService = imageStorageService;
    }

    @Cacheable(value = "restaurants", key = "T(String).format('%s|%s|%s|%d|%d', #search ?: '', #city ?: '', #cuisine ?: '', #page, #size)")
    @Transactional(readOnly = true)
    public PagedResponse<RestaurantDtos.RestaurantResponse> browseApproved(
            String search, String city, String cuisine, int page, int size) {
        Page<RestaurantDtos.RestaurantResponse> result = restaurantRepository
                .searchApproved(blankToNull(search), blankToNull(city), blankToNull(cuisine), PageRequest.of(page, size))
                .map(RestaurantDtos.RestaurantResponse::from);
        return PagedResponse.from(result);
    }

    @Transactional(readOnly = true)
    public RestaurantDtos.RestaurantResponse getPublicById(Long id) {
        Restaurant r = restaurantRepository.findById(id)
                .filter(rest -> rest.getApprovalStatus() == ApprovalStatus.APPROVED)
                .orElseThrow(() -> ApiException.notFound("Restaurant not found"));
        return RestaurantDtos.RestaurantResponse.from(r);
    }

    @Cacheable(value = "restaurantMenu", key = "#restaurantId")
    @Transactional(readOnly = true)
    public RestaurantDtos.RestaurantMenuResponse getPublicMenu(Long restaurantId) {
        Restaurant r = restaurantRepository.findById(restaurantId)
                .filter(rest -> rest.getApprovalStatus() == ApprovalStatus.APPROVED)
                .orElseThrow(() -> ApiException.notFound("Restaurant not found"));

        List<RestaurantDtos.CategoryResponse> categories = categoryRepository
                .findByRestaurantIdOrderBySortOrderAscIdAsc(restaurantId)
                .stream()
                .map(RestaurantDtos.CategoryResponse::from)
                .toList();

        List<RestaurantDtos.MenuItemResponse> items = menuItemRepository
                .findByRestaurantIdWithCategory(restaurantId)
                .stream()
                .map(RestaurantDtos.MenuItemResponse::from)
                .toList();

        return new RestaurantDtos.RestaurantMenuResponse(
                RestaurantDtos.RestaurantResponse.from(r), categories, items);
    }

    @Transactional(readOnly = true)
    public List<RestaurantDtos.RestaurantResponse> getOwnerRestaurants(Long ownerId) {
        return restaurantRepository.findByOwnerIdOrderByIdAsc(ownerId)
                .stream()
                .map(RestaurantDtos.RestaurantResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RestaurantDtos.RestaurantMenuResponse getOwnerMenu(Long ownerId, Long restaurantId) {
        Restaurant r = resolveOwnerRestaurant(ownerId, restaurantId);
        List<RestaurantDtos.CategoryResponse> categories = categoryRepository
                .findByRestaurantIdOrderBySortOrderAscIdAsc(r.getId())
                .stream()
                .map(RestaurantDtos.CategoryResponse::from)
                .toList();
        List<RestaurantDtos.MenuItemResponse> items = menuItemRepository
                .findByRestaurantIdWithCategory(r.getId())
                .stream()
                .map(RestaurantDtos.MenuItemResponse::from)
                .toList();
        return new RestaurantDtos.RestaurantMenuResponse(
                RestaurantDtos.RestaurantResponse.from(r), categories, items);
    }

    @Caching(evict = {
            @CacheEvict(value = "restaurants", allEntries = true)
    })
    @Transactional
    public RestaurantDtos.RestaurantResponse createRestaurant(Long ownerId, RestaurantDtos.RestaurantRequest req) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> ApiException.notFound("Owner not found"));

        Restaurant r = new Restaurant();
        r.setOwner(owner);
        r.setName(req.getName().trim());
        r.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        r.setCity(req.getCity().trim());
        r.setCuisine(req.getCuisine().trim());
        r.setAddressLine(req.getAddressLine().trim());
        r.setApprovalStatus(ApprovalStatus.PENDING);
        r.setOpen(false);
        return RestaurantDtos.RestaurantResponse.from(restaurantRepository.save(r));
    }

    @Caching(evict = {
            @CacheEvict(value = "restaurants", allEntries = true),
            @CacheEvict(value = "restaurantMenu", allEntries = true)
    })
    @Transactional
    public RestaurantDtos.RestaurantResponse updateRestaurant(Long ownerId, Long restaurantId, RestaurantDtos.RestaurantRequest req) {
        Restaurant r = resolveOwnerRestaurant(ownerId, restaurantId);
        r.setName(req.getName().trim());
        r.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        r.setCity(req.getCity().trim());
        r.setCuisine(req.getCuisine().trim());
        r.setAddressLine(req.getAddressLine().trim());
        return RestaurantDtos.RestaurantResponse.from(restaurantRepository.save(r));
    }

    @Caching(evict = {
            @CacheEvict(value = "restaurants", allEntries = true),
            @CacheEvict(value = "restaurantMenu", allEntries = true)
    })
    @Transactional
    public RestaurantDtos.RestaurantResponse setOpen(Long ownerId, Long restaurantId, boolean open) {
        Restaurant r = resolveOwnerRestaurant(ownerId, restaurantId);
        if (open && r.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw ApiException.conflict("NOT_APPROVED", "Restaurant must be approved by admin before opening");
        }
        r.setOpen(open);
        return RestaurantDtos.RestaurantResponse.from(restaurantRepository.save(r));
    }

    @CacheEvict(value = "restaurantMenu", allEntries = true)
    @Transactional
    public RestaurantDtos.CategoryResponse createCategory(Long ownerId, RestaurantDtos.CategoryRequest req) {
        Restaurant r = resolveOwnerRestaurant(ownerId, req.getRestaurantId());
        Category c = new Category();
        c.setRestaurant(r);
        c.setName(req.getName().trim());
        c.setSortOrder(req.getSortOrder());
        return RestaurantDtos.CategoryResponse.from(categoryRepository.save(c));
    }

    @CacheEvict(value = "restaurantMenu", allEntries = true)
    @Transactional
    public RestaurantDtos.CategoryResponse updateCategory(Long ownerId, Long categoryId, RestaurantDtos.CategoryRequest req) {
        Category c = categoryRepository.findById(categoryId)
                .orElseThrow(() -> ApiException.notFound("Category not found"));
        if (!c.getRestaurant().getOwner().getId().equals(ownerId)) {
            throw ApiException.forbidden("You do not own this restaurant");
        }
        c.setName(req.getName().trim());
        c.setSortOrder(req.getSortOrder());
        return RestaurantDtos.CategoryResponse.from(categoryRepository.save(c));
    }

    @CacheEvict(value = "restaurantMenu", allEntries = true)
    @Transactional
    public void deleteCategory(Long ownerId, Long categoryId) {
        Category c = categoryRepository.findById(categoryId)
                .orElseThrow(() -> ApiException.notFound("Category not found"));
        if (!c.getRestaurant().getOwner().getId().equals(ownerId)) {
            throw ApiException.forbidden("You do not own this restaurant");
        }
        if (menuItemRepository.existsByCategoryId(categoryId)) {
            throw ApiException.conflict("CATEGORY_IN_USE", "Remove or reassign menu items before deleting category");
        }
        categoryRepository.delete(c);
    }

    @CacheEvict(value = "restaurantMenu", allEntries = true)
    @Transactional
    public RestaurantDtos.MenuItemResponse createMenuItem(Long ownerId, RestaurantDtos.MenuItemRequest req) {
        Restaurant r = resolveOwnerRestaurant(ownerId, req.getRestaurantId());
        Category cat = categoryRepository.findByIdAndRestaurantId(req.getCategoryId(), r.getId())
                .orElseThrow(() -> ApiException.notFound("Category not found for this restaurant"));

        MenuItem item = new MenuItem();
        item.setRestaurant(r);
        item.setCategory(cat);
        item.setName(req.getName().trim());
        item.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        item.setPrice(req.getPrice());
        item.setVeg(req.isVeg());
        item.setAvailable(req.isAvailable());
        return RestaurantDtos.MenuItemResponse.from(menuItemRepository.save(item));
    }

    @CacheEvict(value = "restaurantMenu", allEntries = true)
    @Transactional
    public RestaurantDtos.MenuItemResponse updateMenuItem(Long ownerId, Long itemId, RestaurantDtos.MenuItemRequest req) {
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> ApiException.notFound("Menu item not found"));
        if (!item.getRestaurant().getOwner().getId().equals(ownerId)) {
            throw ApiException.forbidden("You do not own this restaurant");
        }
        Category cat = categoryRepository.findByIdAndRestaurantId(req.getCategoryId(), item.getRestaurant().getId())
                .orElseThrow(() -> ApiException.notFound("Category not found for this restaurant"));

        item.setCategory(cat);
        item.setName(req.getName().trim());
        item.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        item.setPrice(req.getPrice());
        item.setVeg(req.isVeg());
        item.setAvailable(req.isAvailable());
        return RestaurantDtos.MenuItemResponse.from(menuItemRepository.save(item));
    }

    @CacheEvict(value = "restaurantMenu", allEntries = true)
    @Transactional
    public void deleteMenuItem(Long ownerId, Long itemId) {
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> ApiException.notFound("Menu item not found"));
        if (!item.getRestaurant().getOwner().getId().equals(ownerId)) {
            throw ApiException.forbidden("You do not own this restaurant");
        }
        menuItemRepository.delete(item);
    }

    @CacheEvict(value = "restaurantMenu", allEntries = true)
    @Transactional
    public RestaurantDtos.MenuItemResponse uploadMenuImage(Long ownerId, Long itemId, MultipartFile file) {
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> ApiException.notFound("Menu item not found"));
        if (!item.getRestaurant().getOwner().getId().equals(ownerId)) {
            throw ApiException.forbidden("You do not own this restaurant");
        }
        String imagePath = imageStorageService.storeMenuImage(file);
        item.setImagePath(imagePath);
        return RestaurantDtos.MenuItemResponse.from(menuItemRepository.save(item));
    }

    public Restaurant resolveOwnerRestaurant(Long ownerId, Long restaurantId) {
        if (restaurantId != null) {
            return restaurantRepository.findByIdAndOwnerId(restaurantId, ownerId)
                    .orElseThrow(() -> ApiException.forbidden("Restaurant not found or not owned by you"));
        }
        List<Restaurant> owned = restaurantRepository.findByOwnerIdOrderByIdAsc(ownerId);
        if (owned.isEmpty()) {
            throw ApiException.notFound("No restaurant profile found for this owner");
        }
        return owned.get(0);
    }

    private String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
