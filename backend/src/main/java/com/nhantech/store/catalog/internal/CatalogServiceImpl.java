package com.nhantech.store.catalog.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.catalog.CatalogAdminService;
import com.nhantech.store.catalog.CatalogDtos.BrandDto;
import com.nhantech.store.catalog.CatalogDtos.BrandRequest;
import com.nhantech.store.catalog.CatalogDtos.CategoryDto;
import com.nhantech.store.catalog.CatalogDtos.CategoryRequest;
import com.nhantech.store.catalog.CatalogDtos.CreateVariantRequest;
import com.nhantech.store.catalog.CatalogDtos.ProductDetailDto;
import com.nhantech.store.catalog.CatalogDtos.ProductImageDto;
import com.nhantech.store.catalog.CatalogDtos.ProductSummaryDto;
import com.nhantech.store.catalog.CatalogDtos.ProductVariantDto;
import com.nhantech.store.catalog.CatalogDtos.PublishedProductDetailData;
import com.nhantech.store.catalog.CatalogDtos.PublishedProductSummaryData;
import com.nhantech.store.catalog.CatalogDtos.SaveProductRequest;
import com.nhantech.store.catalog.CatalogDtos.UpdateVariantRequest;
import com.nhantech.store.catalog.CatalogDtos.VariantLookupDto;
import com.nhantech.store.catalog.CatalogQueryService;
import com.nhantech.store.catalog.ProductStatus;
import com.nhantech.store.catalog.ProductVariantCreatedEvent;
import com.nhantech.store.catalog.VariantStatus;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.common.security.AuthPrincipal;
import com.nhantech.store.common.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
class CatalogServiceImpl implements CatalogAdminService, CatalogQueryService {

    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final ImageStorageService imageStorageService;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    CatalogServiceImpl(
        BrandRepository brandRepository,
        CategoryRepository categoryRepository,
        ProductRepository productRepository,
        ProductVariantRepository variantRepository,
        ProductImageRepository imageRepository,
        ImageStorageService imageStorageService,
        AuditService auditService,
        ApplicationEventPublisher eventPublisher
    ) {
        this.brandRepository = brandRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
        this.imageRepository = imageRepository;
        this.imageStorageService = imageStorageService;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BrandDto> listBrands() {
        return brandRepository.findAllByOrderByNameAsc().stream().map(this::toBrandDto).toList();
    }

    @Override
    @Transactional
    public BrandDto createBrand(BrandRequest request, String clientIp) {
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (brandRepository.existsByNameIgnoreCase(name)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Tên thương hiệu đã tồn tại");
        }
        if (brandRepository.existsBySlugIgnoreCase(slug)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Slug thương hiệu đã tồn tại");
        }

        BrandEntity entity = new BrandEntity();
        entity.setName(name);
        entity.setSlug(slug);
        entity.setDescription(trimOrNull(request.description()));
        entity.setActive(request.active() == null || request.active());
        BrandEntity saved = brandRepository.save(entity);

        recordAudit("BRAND_CREATED", "BRAND", String.valueOf(saved.getId()), "Created brand " + saved.getName(), clientIp);
        return toBrandDto(saved);
    }

    @Override
    @Transactional
    public BrandDto updateBrand(Long id, BrandRequest request, String clientIp) {
        BrandEntity entity = brandRepository.findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy thương hiệu"));

        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (brandRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Tên thương hiệu đã tồn tại");
        }
        if (brandRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Slug thương hiệu đã tồn tại");
        }

        entity.setName(name);
        entity.setSlug(slug);
        entity.setDescription(trimOrNull(request.description()));
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        BrandEntity saved = brandRepository.save(entity);

        recordAudit("BRAND_UPDATED", "BRAND", String.valueOf(saved.getId()), "Updated brand " + saved.getName(), clientIp);
        return toBrandDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDto> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream().map(this::toCategoryDto).toList();
    }

    @Override
    @Transactional
    public CategoryDto createCategory(CategoryRequest request, String clientIp) {
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Tên danh mục đã tồn tại");
        }
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Slug danh mục đã tồn tại");
        }
        validateParentCategory(null, request.parentId());

        CategoryEntity entity = new CategoryEntity();
        entity.setParentId(request.parentId());
        entity.setName(name);
        entity.setSlug(slug);
        entity.setDescription(trimOrNull(request.description()));
        entity.setActive(request.active() == null || request.active());
        CategoryEntity saved = categoryRepository.save(entity);

        recordAudit("CATEGORY_CREATED", "CATEGORY", String.valueOf(saved.getId()), "Created category " + saved.getName(), clientIp);
        return toCategoryDto(saved);
    }

    @Override
    @Transactional
    public CategoryDto updateCategory(Long id, CategoryRequest request, String clientIp) {
        CategoryEntity entity = categoryRepository.findById(id)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy danh mục"));

        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Tên danh mục đã tồn tại");
        }
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Slug danh mục đã tồn tại");
        }
        validateParentCategory(id, request.parentId());

        entity.setParentId(request.parentId());
        entity.setName(name);
        entity.setSlug(slug);
        entity.setDescription(trimOrNull(request.description()));
        if (request.active() != null) {
            entity.setActive(request.active());
        }
        CategoryEntity saved = categoryRepository.save(entity);

        recordAudit("CATEGORY_UPDATED", "CATEGORY", String.valueOf(saved.getId()), "Updated category " + saved.getName(), clientIp);
        return toCategoryDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryDto> listProducts(
        String keyword,
        ProductStatus status,
        Long brandId,
        Long categoryId,
        Pageable pageable
    ) {
        Specification<ProductEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("slug")), pattern)
                ));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (brandId != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), brandId));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Pageable sorted = PageRequest.of(
            pageable.getPageNumber(),
            pageable.getPageSize(),
            Sort.by(Sort.Direction.DESC, "updatedAt")
        );
        Page<ProductEntity> page = productRepository.findAll(spec, sorted);

        List<Long> productIds = page.getContent().stream().map(ProductEntity::getId).toList();
        Map<Long, List<ProductVariantEntity>> variantsByProduct = productIds.isEmpty()
            ? Map.of()
            : variantRepository.findByProductIdInOrderByIdAsc(productIds).stream()
                .collect(Collectors.groupingBy(v -> v.getProduct().getId()));
        Map<Long, List<ProductImageEntity>> imagesByProduct = productIds.isEmpty()
            ? Map.of()
            : imageRepository.findByProductIdInOrderByPrimaryDescSortOrderAscIdAsc(productIds).stream()
                .collect(Collectors.groupingBy(ProductImageEntity::getProductId));

        return PageResponse.from(page.map(p -> {
            List<ProductVariantEntity> variants = variantsByProduct.getOrDefault(p.getId(), List.of());
            List<ProductImageEntity> images = imagesByProduct.getOrDefault(p.getId(), List.of());
            BigDecimal minPrice = variants.stream()
                .filter(v -> v.getStatus() == VariantStatus.ACTIVE)
                .map(ProductVariantEntity::getPrice)
                .min(BigDecimal::compareTo)
                .orElse(variants.stream().map(ProductVariantEntity::getPrice).min(BigDecimal::compareTo).orElse(null));
            String primaryImage = images.isEmpty() ? null : images.get(0).getImageUrl();

            return new ProductSummaryDto(
                p.getId(),
                p.getName(),
                p.getSlug(),
                p.getBrand().getId(),
                p.getBrand().getName(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getStatus(),
                primaryImage,
                minPrice,
                variants.size(),
                p.getUpdatedAt()
            );
        }));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailDto getProduct(Long productId) {
        ProductEntity product = findProductOrThrow(productId);
        return toDetailDto(product);
    }

    @Override
    @Transactional
    public ProductDetailDto createProduct(SaveProductRequest request, String clientIp) {
        BrandEntity brand = brandRepository.findById(request.brandId())
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy thương hiệu"));
        CategoryEntity category = categoryRepository.findById(request.categoryId())
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy danh mục"));

        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (productRepository.existsBySlugIgnoreCase(slug)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Slug sản phẩm đã tồn tại");
        }

        ProductEntity entity = new ProductEntity();
        entity.setBrand(brand);
        entity.setCategory(category);
        entity.setName(name);
        entity.setSlug(slug);
        entity.setShortDescription(trimOrNull(request.shortDescription()));
        entity.setDescription(trimOrNull(request.description()));
        entity.setSpecsText(trimOrNull(request.specsText()));
        entity.setStatus(request.status() != null ? request.status() : ProductStatus.DRAFT);
        ProductEntity saved = productRepository.save(entity);

        recordAudit("PRODUCT_CREATED", "PRODUCT", String.valueOf(saved.getId()), "Created product " + saved.getName(), clientIp);
        return toDetailDto(saved);
    }

    @Override
    @Transactional
    public ProductDetailDto updateProduct(Long productId, SaveProductRequest request, String clientIp) {
        ProductEntity entity = findProductOrThrow(productId);
        BrandEntity brand = brandRepository.findById(request.brandId())
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy thương hiệu"));
        CategoryEntity category = categoryRepository.findById(request.categoryId())
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy danh mục"));

        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);
        if (productRepository.existsBySlugIgnoreCaseAndIdNot(slug, productId)) {
            throw new AppException(ErrorCode.DUPLICATE_RESOURCE, "Slug sản phẩm đã tồn tại");
        }

        entity.setBrand(brand);
        entity.setCategory(category);
        entity.setName(name);
        entity.setSlug(slug);
        entity.setShortDescription(trimOrNull(request.shortDescription()));
        entity.setDescription(trimOrNull(request.description()));
        entity.setSpecsText(trimOrNull(request.specsText()));
        if (request.status() != null) {
            entity.setStatus(request.status());
        }
        ProductEntity saved = productRepository.save(entity);

        recordAudit("PRODUCT_UPDATED", "PRODUCT", String.valueOf(saved.getId()), "Updated product " + saved.getName(), clientIp);
        return toDetailDto(saved);
    }

    @Override
    @Transactional
    public ProductDetailDto updateProductStatus(Long productId, ProductStatus status, String clientIp) {
        ProductEntity entity = findProductOrThrow(productId);
        ProductStatus prev = entity.getStatus();
        entity.setStatus(status);
        ProductEntity saved = productRepository.save(entity);

        recordAudit(
            "PRODUCT_STATUS_UPDATED",
            "PRODUCT",
            String.valueOf(saved.getId()),
            "status: " + prev + " -> " + status,
            clientIp
        );
        return toDetailDto(saved);
    }

    @Override
    @Transactional
    public ProductVariantDto createVariant(Long productId, CreateVariantRequest request, String clientIp) {
        ProductEntity product = findProductOrThrow(productId);
        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (variantRepository.existsBySkuIgnoreCase(sku)) {
            throw new AppException(ErrorCode.SKU_ALREADY_EXISTS);
        }

        ProductVariantEntity entity = new ProductVariantEntity();
        entity.setProduct(product);
        entity.setSku(sku);
        entity.setName(request.name().trim());
        entity.setAttributesText(trimOrNull(request.attributesText()));
        entity.setPrice(request.price());
        entity.setCompareAtPrice(request.compareAtPrice());
        entity.setStatus(VariantStatus.ACTIVE);
        ProductVariantEntity saved = variantRepository.save(entity);

        eventPublisher.publishEvent(new ProductVariantCreatedEvent(
            saved.getId(),
            saved.getSku(),
            product.getName(),
            saved.getName()
        ));

        recordAudit(
            "VARIANT_CREATED",
            "PRODUCT_VARIANT",
            String.valueOf(saved.getId()),
            "Created SKU " + saved.getSku() + " for product #" + productId,
            clientIp
        );
        return toVariantDto(saved);
    }

    @Override
    @Transactional
    public ProductVariantDto updateVariant(Long variantId, UpdateVariantRequest request, String clientIp) {
        ProductVariantEntity entity = variantRepository.findById(variantId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy biến thể"));

        String sku = request.sku().trim().toUpperCase(Locale.ROOT);
        if (variantRepository.existsBySkuIgnoreCaseAndIdNot(sku, variantId)) {
            throw new AppException(ErrorCode.SKU_ALREADY_EXISTS);
        }

        entity.setSku(sku);
        entity.setName(request.name().trim());
        entity.setAttributesText(trimOrNull(request.attributesText()));
        entity.setPrice(request.price());
        entity.setCompareAtPrice(request.compareAtPrice());
        if (request.status() != null) {
            entity.setStatus(request.status());
        }
        ProductVariantEntity saved = variantRepository.save(entity);

        recordAudit("VARIANT_UPDATED", "PRODUCT_VARIANT", String.valueOf(saved.getId()), "Updated SKU " + saved.getSku(), clientIp);
        return toVariantDto(saved);
    }

    @Override
    @Transactional
    public ProductVariantDto discontinueVariant(Long variantId, String clientIp) {
        ProductVariantEntity entity = variantRepository.findById(variantId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy biến thể"));
        entity.setStatus(VariantStatus.DISCONTINUED);
        ProductVariantEntity saved = variantRepository.save(entity);

        recordAudit(
            "VARIANT_DISCONTINUED",
            "PRODUCT_VARIANT",
            String.valueOf(saved.getId()),
            "Discontinued SKU " + saved.getSku(),
            clientIp
        );
        return toVariantDto(saved);
    }

    @Override
    @Transactional
    public ProductImageDto uploadProductImage(
        Long productId,
        MultipartFile file,
        String altText,
        boolean primary,
        String clientIp
    ) {
        findProductOrThrow(productId);
        String url = imageStorageService.storeProductImage(file);
        return saveImageRecord(productId, url, altText, primary, clientIp);
    }

    @Override
    @Transactional
    public ProductImageDto addImageUrl(Long productId, String imageUrl, String altText, boolean primary, String clientIp) {
        findProductOrThrow(productId);
        if (!StringUtils.hasText(imageUrl)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Đường dẫn hình ảnh không được để trống");
        }
        return saveImageRecord(productId, imageUrl.trim(), altText, primary, clientIp);
    }

    @Override
    @Transactional
    public void setPrimaryImage(Long productId, Long imageId, String clientIp) {
        findProductOrThrow(productId);
        List<ProductImageEntity> images = imageRepository.findByProductIdOrderByPrimaryDescSortOrderAscIdAsc(productId);
        boolean found = false;
        for (ProductImageEntity img : images) {
            if (img.getId().equals(imageId)) {
                img.setPrimary(true);
                found = true;
            } else {
                img.setPrimary(false);
            }
        }
        if (!found) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hình ảnh của sản phẩm");
        }
        imageRepository.saveAll(images);
        recordAudit("PRODUCT_IMAGE_PRIMARY_SET", "PRODUCT_IMAGE", String.valueOf(imageId), "Product #" + productId, clientIp);
    }

    @Override
    @Transactional
    public void deleteImage(Long productId, Long imageId, String clientIp) {
        ProductImageEntity img = imageRepository.findById(imageId)
            .filter(i -> i.getProductId().equals(productId))
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy hình ảnh"));

        String url = img.getImageUrl();
        boolean wasPrimary = img.isPrimary();
        imageRepository.delete(img);
        imageStorageService.deleteLocalIfManaged(url);

        if (wasPrimary) {
            List<ProductImageEntity> remaining = imageRepository.findByProductIdOrderByPrimaryDescSortOrderAscIdAsc(productId);
            if (!remaining.isEmpty()) {
                remaining.get(0).setPrimary(true);
                imageRepository.save(remaining.get(0));
            }
        }
        recordAudit("PRODUCT_IMAGE_DELETED", "PRODUCT_IMAGE", String.valueOf(imageId), "Product #" + productId, clientIp);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VariantLookupDto> findVariantById(Long variantId) {
        return variantRepository.findById(variantId).map(v -> {
            String primaryImage = imageRepository
                .findByProductIdOrderByPrimaryDescSortOrderAscIdAsc(v.getProduct().getId())
                .stream()
                .findFirst()
                .map(ProductImageEntity::getImageUrl)
                .orElse(null);
            return toLookupDto(v, primaryImage);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, VariantLookupDto> findVariantsByIds(Collection<Long> variantIds) {
        if (variantIds == null || variantIds.isEmpty()) {
            return Map.of();
        }
        List<ProductVariantEntity> variants = variantRepository.findAllById(variantIds);
        List<Long> productIds = variants.stream().map(v -> v.getProduct().getId()).distinct().toList();
        Map<Long, String> primaryImages = productIds.isEmpty()
            ? Map.of()
            : imageRepository.findByProductIdInOrderByPrimaryDescSortOrderAscIdAsc(productIds).stream()
                .collect(Collectors.toMap(
                    ProductImageEntity::getProductId,
                    ProductImageEntity::getImageUrl,
                    (first, ignored) -> first
                ));

        return variants.stream()
            .map(v -> toLookupDto(v, primaryImages.get(v.getProduct().getId())))
            .collect(Collectors.toMap(VariantLookupDto::variantId, Function.identity()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VariantLookupDto> listAllVariants() {
        return variantRepository.findAllByOrderByIdAsc().stream()
            .map(v -> toLookupDto(v, null))
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BrandDto> listActiveBrands() {
        return brandRepository.findAllByOrderByNameAsc().stream()
            .filter(BrandEntity::isActive)
            .map(this::toBrandDto)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDto> listActiveCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
            .filter(CategoryEntity::isActive)
            .map(this::toCategoryDto)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PublishedProductSummaryData> searchPublishedProducts(
        String keyword,
        Long categoryId,
        String categorySlug,
        Long brandId,
        String brandSlug,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String attributeQuery,
        Set<Long> requiredVariantIds,
        String sortBy,
        Pageable pageable
    ) {
        if (requiredVariantIds != null && requiredVariantIds.isEmpty()) {
            return new PageResponse<>(List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0);
        }

        Specification<ProductEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), ProductStatus.PUBLISHED));
            predicates.add(cb.isTrue(root.get("brand").get("active")));
            predicates.add(cb.isTrue(root.get("category").get("active")));

            if (StringUtils.hasText(keyword)) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(cb.coalesce(root.get("shortDescription"), "")), pattern),
                    cb.like(cb.lower(cb.coalesce(root.get("specsText"), "")), pattern)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (StringUtils.hasText(categorySlug)) {
                predicates.add(cb.equal(cb.lower(root.get("category").get("slug")), categorySlug.trim().toLowerCase(Locale.ROOT)));
            }
            if (brandId != null) {
                predicates.add(cb.equal(root.get("brand").get("id"), brandId));
            }
            if (StringUtils.hasText(brandSlug)) {
                predicates.add(cb.equal(cb.lower(root.get("brand").get("slug")), brandSlug.trim().toLowerCase(Locale.ROOT)));
            }

            // Require at least one ACTIVE variant matching price/attribute/in-stock constraints
            Subquery<Long> variantSub = query.subquery(Long.class);
            Root<ProductVariantEntity> vRoot = variantSub.from(ProductVariantEntity.class);
            List<Predicate> vPreds = new ArrayList<>();
            vPreds.add(cb.equal(vRoot.get("product").get("id"), root.get("id")));
            vPreds.add(cb.equal(vRoot.get("status"), VariantStatus.ACTIVE));

            if (minPrice != null) {
                vPreds.add(cb.greaterThanOrEqualTo(vRoot.get("price"), minPrice));
            }
            if (maxPrice != null) {
                vPreds.add(cb.lessThanOrEqualTo(vRoot.get("price"), maxPrice));
            }
            if (requiredVariantIds != null) {
                vPreds.add(vRoot.get("id").in(requiredVariantIds));
            }
            if (StringUtils.hasText(attributeQuery)) {
                String attrPattern = "%" + attributeQuery.trim().toLowerCase(Locale.ROOT) + "%";
                vPreds.add(cb.or(
                    cb.like(cb.lower(vRoot.get("name")), attrPattern),
                    cb.like(cb.lower(cb.coalesce(vRoot.get("attributesText"), "")), attrPattern),
                    cb.like(cb.lower(cb.coalesce(root.get("specsText"), "")), attrPattern)
                ));
            }
            variantSub.select(vRoot.get("id")).where(vPreds.toArray(Predicate[]::new));
            predicates.add(cb.exists(variantSub));

            return cb.and(predicates.toArray(Predicate[]::new));
        };

        String normalizedSort = sortBy == null ? "newest" : sortBy.trim().toLowerCase(Locale.ROOT);
        if ("price_asc".equals(normalizedSort) || "price_desc".equals(normalizedSort)) {
            List<ProductEntity> allMatched = productRepository.findAll(spec);
            List<PublishedProductSummaryData> summaries = toPublishedSummaries(allMatched, minPrice, maxPrice, requiredVariantIds);
            Comparator<PublishedProductSummaryData> cmp = Comparator.comparing(
                PublishedProductSummaryData::minPrice,
                Comparator.nullsLast(BigDecimal::compareTo)
            );
            if ("price_desc".equals(normalizedSort)) {
                cmp = cmp.reversed();
            }
            List<PublishedProductSummaryData> sorted = summaries.stream().sorted(cmp).toList();
            int total = sorted.size();
            int fromIndex = Math.min((int) pageable.getOffset(), total);
            int toIndex = Math.min(fromIndex + pageable.getPageSize(), total);
            int totalPages = pageable.getPageSize() == 0 ? 1 : (int) Math.ceil((double) total / pageable.getPageSize());
            return new PageResponse<>(sorted.subList(fromIndex, toIndex), pageable.getPageNumber(), pageable.getPageSize(), total, totalPages);
        }

        Sort sort = "name_asc".equals(normalizedSort)
            ? Sort.by(Sort.Direction.ASC, "name")
            : Sort.by(Sort.Direction.DESC, "createdAt");
        Pageable sortedPageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
        Page<ProductEntity> page = productRepository.findAll(spec, sortedPageable);
        List<PublishedProductSummaryData> items = toPublishedSummaries(page.getContent(), minPrice, maxPrice, requiredVariantIds);
        return new PageResponse<>(items, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublishedProductDetailData> findPublishedProductById(Long productId) {
        return productRepository.findById(productId)
            .filter(this::isPubliclyVisible)
            .map(this::toPublishedDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublishedProductDetailData> findPublishedProductBySlug(String slug) {
        if (!StringUtils.hasText(slug)) {
            return Optional.empty();
        }
        Specification<ProductEntity> spec = (root, query, cb) -> cb.and(
            cb.equal(cb.lower(root.get("slug")), slug.trim().toLowerCase(Locale.ROOT)),
            cb.equal(root.get("status"), ProductStatus.PUBLISHED)
        );
        return productRepository.findOne(spec)
            .filter(this::isPubliclyVisible)
            .map(this::toPublishedDetail);
    }

    private boolean isPubliclyVisible(ProductEntity product) {
        return product.getStatus() == ProductStatus.PUBLISHED
            && product.getBrand().isActive()
            && product.getCategory().isActive();
    }

    private List<PublishedProductSummaryData> toPublishedSummaries(
        List<ProductEntity> products,
        BigDecimal minPriceFilter,
        BigDecimal maxPriceFilter,
        Set<Long> requiredVariantIds
    ) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = products.stream().map(ProductEntity::getId).toList();
        Map<Long, List<ProductVariantEntity>> variantsByProduct = variantRepository
            .findByProductIdInOrderByIdAsc(productIds).stream()
            .filter(v -> v.getStatus() == VariantStatus.ACTIVE)
            .collect(Collectors.groupingBy(v -> v.getProduct().getId()));
        Map<Long, String> primaryImages = imageRepository
            .findByProductIdInOrderByPrimaryDescSortOrderAscIdAsc(productIds).stream()
            .collect(Collectors.toMap(
                ProductImageEntity::getProductId,
                ProductImageEntity::getImageUrl,
                (first, ignored) -> first
            ));

        return products.stream().map(p -> {
            List<ProductVariantEntity> activeVariants = variantsByProduct.getOrDefault(p.getId(), List.of());
            List<ProductVariantEntity> matchedVariants = activeVariants.stream()
                .filter(v -> minPriceFilter == null || v.getPrice().compareTo(minPriceFilter) >= 0)
                .filter(v -> maxPriceFilter == null || v.getPrice().compareTo(maxPriceFilter) <= 0)
                .filter(v -> requiredVariantIds == null || requiredVariantIds.contains(v.getId()))
                .toList();
            List<ProductVariantEntity> pricePool = matchedVariants.isEmpty() ? activeVariants : matchedVariants;

            ProductVariantEntity cheapest = pricePool.stream()
                .min(Comparator.comparing(ProductVariantEntity::getPrice))
                .orElse(null);

            return new PublishedProductSummaryData(
                p.getId(),
                p.getName(),
                p.getSlug(),
                p.getBrand().getId(),
                p.getBrand().getName(),
                p.getBrand().getSlug(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getCategory().getSlug(),
                p.getShortDescription(),
                primaryImages.get(p.getId()),
                cheapest != null ? cheapest.getPrice() : null,
                cheapest != null ? cheapest.getCompareAtPrice() : null,
                activeVariants.stream().map(ProductVariantEntity::getId).toList()
            );
        }).toList();
    }

    private PublishedProductDetailData toPublishedDetail(ProductEntity p) {
        List<ProductVariantDto> activeVariants = variantRepository.findByProductIdOrderByIdAsc(p.getId()).stream()
            .filter(v -> v.getStatus() == VariantStatus.ACTIVE)
            .map(this::toVariantDto)
            .toList();
        List<ProductImageDto> images = imageRepository.findByProductIdOrderByPrimaryDescSortOrderAscIdAsc(p.getId()).stream()
            .map(this::toImageDto)
            .toList();

        return new PublishedProductDetailData(
            p.getId(),
            p.getName(),
            p.getSlug(),
            p.getBrand().getId(),
            p.getBrand().getName(),
            p.getBrand().getSlug(),
            p.getCategory().getId(),
            p.getCategory().getName(),
            p.getCategory().getSlug(),
            p.getShortDescription(),
            p.getDescription(),
            p.getSpecsText(),
            images,
            activeVariants
        );
    }

    private ProductImageDto saveImageRecord(
        Long productId,
        String url,
        String altText,
        boolean primary,
        String clientIp
    ) {
        int existingCount = imageRepository.countByProductId(productId);
        boolean shouldBePrimary = primary || existingCount == 0;
        if (shouldBePrimary && existingCount > 0) {
            List<ProductImageEntity> existing = imageRepository.findByProductIdOrderByPrimaryDescSortOrderAscIdAsc(productId);
            existing.forEach(i -> i.setPrimary(false));
            imageRepository.saveAll(existing);
        }

        ProductImageEntity img = new ProductImageEntity();
        img.setProductId(productId);
        img.setImageUrl(url);
        img.setAltText(trimOrNull(altText));
        img.setPrimary(shouldBePrimary);
        img.setSortOrder(existingCount);
        ProductImageEntity saved = imageRepository.save(img);

        recordAudit("PRODUCT_IMAGE_ADDED", "PRODUCT_IMAGE", String.valueOf(saved.getId()), "Added image to product #" + productId, clientIp);
        return toImageDto(saved);
    }

    private void validateParentCategory(Long selfId, Long parentId) {
        if (parentId == null) {
            return;
        }
        if (selfId != null && selfId.equals(parentId)) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Danh mục cha không thể là chính nó");
        }
        if (!categoryRepository.existsById(parentId)) {
            throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy danh mục cha");
        }
    }

    private ProductEntity findProductOrThrow(Long productId) {
        return productRepository.findById(productId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    private String resolveSlug(String rawSlug, String nameFallback) {
        String slug = SlugUtils.toSlug(rawSlug, nameFallback);
        if (!StringUtils.hasText(slug)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Không thể tạo slug hợp lệ");
        }
        return slug;
    }

    private String trimOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void recordAudit(String action, String targetType, String targetId, String details, String ipAddress) {
        AuthPrincipal actor = SecurityUtils.currentPrincipal().orElse(null);
        auditService.record(AuditCommand.success(
            actor != null ? actor.userId() : null,
            actor != null ? actor.email() : "SYSTEM",
            action,
            targetType,
            targetId,
            details,
            ipAddress
        ));
    }

    private BrandDto toBrandDto(BrandEntity b) {
        return new BrandDto(b.getId(), b.getName(), b.getSlug(), b.getDescription(), b.isActive());
    }

    private CategoryDto toCategoryDto(CategoryEntity c) {
        return new CategoryDto(c.getId(), c.getParentId(), c.getName(), c.getSlug(), c.getDescription(), c.isActive());
    }

    private ProductVariantDto toVariantDto(ProductVariantEntity v) {
        return new ProductVariantDto(
            v.getId(),
            v.getProduct().getId(),
            v.getSku(),
            v.getName(),
            v.getAttributesText(),
            v.getPrice(),
            v.getCompareAtPrice(),
            v.getStatus(),
            v.getCreatedAt()
        );
    }

    private ProductImageDto toImageDto(ProductImageEntity i) {
        return new ProductImageDto(i.getId(), i.getImageUrl(), i.getAltText(), i.isPrimary(), i.getSortOrder());
    }

    private ProductDetailDto toDetailDto(ProductEntity p) {
        List<ProductVariantDto> variants = variantRepository.findByProductIdOrderByIdAsc(p.getId()).stream()
            .map(this::toVariantDto)
            .toList();
        List<ProductImageDto> images = imageRepository.findByProductIdOrderByPrimaryDescSortOrderAscIdAsc(p.getId()).stream()
            .map(this::toImageDto)
            .toList();

        return new ProductDetailDto(
            p.getId(),
            p.getName(),
            p.getSlug(),
            p.getBrand().getId(),
            p.getBrand().getName(),
            p.getCategory().getId(),
            p.getCategory().getName(),
            p.getShortDescription(),
            p.getDescription(),
            p.getSpecsText(),
            p.getStatus(),
            variants,
            images,
            p.getCreatedAt(),
            p.getUpdatedAt()
        );
    }

    private VariantLookupDto toLookupDto(ProductVariantEntity v, String primaryImageUrl) {
        return new VariantLookupDto(
            v.getId(),
            v.getProduct().getId(),
            v.getProduct().getName(),
            v.getProduct().getSlug(),
            v.getName(),
            v.getSku(),
            v.getPrice(),
            v.getStatus(),
            v.getProduct().getStatus(),
            primaryImageUrl
        );
    }
}
