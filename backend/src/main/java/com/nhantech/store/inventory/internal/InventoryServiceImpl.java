package com.nhantech.store.inventory.internal;

import com.nhantech.store.audit.AuditCommand;
import com.nhantech.store.audit.AuditService;
import com.nhantech.store.catalog.CatalogDtos.VariantLookupDto;
import com.nhantech.store.catalog.CatalogQueryService;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.common.security.AuthPrincipal;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.inventory.InventoryAdjustedEvent;
import com.nhantech.store.inventory.InventoryDtos.AdjustStockRequest;
import com.nhantech.store.inventory.InventoryDtos.InventoryItemDto;
import com.nhantech.store.inventory.InventoryDtos.StockMovementDto;
import com.nhantech.store.inventory.InventoryDtos.StockReservationLine;
import com.nhantech.store.inventory.InventoryDtos.WarehouseDto;
import com.nhantech.store.inventory.InventoryService;
import com.nhantech.store.inventory.MovementType;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
class InventoryServiceImpl implements InventoryService {

    private static final String DEFAULT_WAREHOUSE_CODE = "MAIN";

    private final WarehouseRepository warehouseRepository;
    private final InventoryRepository inventoryRepository;
    private final StockMovementRepository movementRepository;
    private final CatalogQueryService catalogQueryService;
    private final AuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    InventoryServiceImpl(
        WarehouseRepository warehouseRepository,
        InventoryRepository inventoryRepository,
        StockMovementRepository movementRepository,
        CatalogQueryService catalogQueryService,
        AuditService auditService,
        ApplicationEventPublisher eventPublisher
    ) {
        this.warehouseRepository = warehouseRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.catalogQueryService = catalogQueryService;
        this.auditService = auditService;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseDto> listWarehouses() {
        return warehouseRepository.findAllByOrderByIdAsc().stream()
            .map(w -> new WarehouseDto(w.getId(), w.getCode(), w.getName(), w.getAddress(), w.isActive()))
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryItemDto> listInventories(String keyword, Pageable pageable) {
        WarehouseEntity warehouse = defaultWarehouse();
        Page<InventoryEntity> page;

        if (StringUtils.hasText(keyword)) {
            String q = keyword.trim().toLowerCase(Locale.ROOT);
            List<Long> matchedVariantIds = catalogQueryService.listAllVariants().stream()
                .filter(v -> v.sku().toLowerCase(Locale.ROOT).contains(q)
                    || v.productName().toLowerCase(Locale.ROOT).contains(q)
                    || v.variantName().toLowerCase(Locale.ROOT).contains(q))
                .map(VariantLookupDto::variantId)
                .toList();
            if (matchedVariantIds.isEmpty()) {
                return new PageResponse<>(List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0);
            }
            page = inventoryRepository.findByWarehouseIdAndVariantIdInOrderByUpdatedAtDesc(
                warehouse.getId(), matchedVariantIds, pageable
            );
        } else {
            page = inventoryRepository.findByWarehouseIdOrderByUpdatedAtDesc(warehouse.getId(), pageable);
        }

        List<Long> variantIds = page.getContent().stream().map(InventoryEntity::getVariantId).toList();
        Map<Long, VariantLookupDto> variants = catalogQueryService.findVariantsByIds(variantIds);

        return PageResponse.from(page.map(inv -> toItemDto(inv, warehouse, variants.get(inv.getVariantId()))));
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryItemDto getByVariantId(Long variantId) {
        WarehouseEntity warehouse = defaultWarehouse();
        VariantLookupDto variant = catalogQueryService.findVariantById(variantId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy biến thể sản phẩm"));
        InventoryEntity inv = inventoryRepository.findByWarehouseIdAndVariantId(warehouse.getId(), variantId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy bản ghi tồn kho"));
        return toItemDto(inv, warehouse, variant);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Integer> getAvailableQuantities(Collection<Long> variantIds) {
        if (variantIds == null || variantIds.isEmpty()) {
            return Map.of();
        }
        WarehouseEntity warehouse = defaultWarehouse();
        return inventoryRepository.findByWarehouseIdAndVariantIdIn(warehouse.getId(), variantIds).stream()
            .collect(Collectors.toMap(InventoryEntity::getVariantId, InventoryEntity::getAvailableQuantity));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> getInStockVariantIds() {
        return inventoryRepository.findInStockVariantIds(defaultWarehouse().getId());
    }

    @Override
    @Transactional
    public InventoryItemDto adjustStock(AdjustStockRequest request, String clientIp) {
        WarehouseEntity warehouse = request.warehouseId() != null
            ? warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy kho"))
            : defaultWarehouse();

        VariantLookupDto variant = catalogQueryService.findVariantById(request.variantId())
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy biến thể sản phẩm"));

        int delta = resolveDelta(request.movementType(), request.quantity());

        InventoryEntity inventory = inventoryRepository
            .findByWarehouseIdAndVariantId(warehouse.getId(), variant.variantId())
            .orElseGet(() -> createEmptyInventory(warehouse.getId(), variant.variantId()));

        int beforeOnHand = inventory.getOnHandQuantity();
        int afterOnHand = beforeOnHand + delta;

        if (afterOnHand < 0 || afterOnHand < inventory.getReservedQuantity()) {
            throw new AppException(ErrorCode.NEGATIVE_STOCK_NOT_ALLOWED);
        }

        inventory.setOnHandQuantity(afterOnHand);
        InventoryEntity savedInventory = inventoryRepository.save(inventory);

        AuthPrincipal actor = SecurityUtils.currentPrincipal().orElse(null);
        Long actorId = actor != null ? actor.userId() : null;
        String actorEmail = actor != null ? actor.email() : "SYSTEM";

        StockMovementEntity movement = new StockMovementEntity();
        movement.setInventoryId(savedInventory.getId());
        movement.setWarehouseId(warehouse.getId());
        movement.setVariantId(variant.variantId());
        movement.setMovementType(request.movementType());
        movement.setQuantityDelta(delta);
        movement.setBeforeOnHand(beforeOnHand);
        movement.setAfterOnHand(afterOnHand);
        movement.setReason(request.reason().trim());
        movement.setReferenceType("MANUAL_ADJUSTMENT");
        movement.setActorUserId(actorId);
        movement.setActorEmail(actorEmail);
        movementRepository.save(movement);

        auditService.record(AuditCommand.success(
            actorId,
            actorEmail,
            "INVENTORY_ADJUSTED",
            "INVENTORY",
            String.valueOf(savedInventory.getId()),
            "SKU=" + variant.sku() + ", type=" + request.movementType()
                + ", delta=" + delta + ", " + beforeOnHand + "->" + afterOnHand + ", reason=" + request.reason().trim(),
            clientIp
        ));

        eventPublisher.publishEvent(new InventoryAdjustedEvent(
            savedInventory.getId(),
            warehouse.getId(),
            variant.variantId(),
            request.movementType(),
            delta,
            afterOnHand,
            savedInventory.getAvailableQuantity(),
            request.reason().trim()
        ));

        return toItemDto(savedInventory, warehouse, variant);
    }

    @Override
    @Transactional
    public void reserveStock(
        List<StockReservationLine> lines,
        String referenceType,
        String referenceId,
        String reason
    ) {
        if (lines == null || lines.isEmpty()) return;
        WarehouseEntity warehouse = defaultWarehouse();
        List<StockReservationLine> sorted = lines.stream()
            .sorted(Comparator.comparing(StockReservationLine::variantId))
            .toList();

        for (StockReservationLine line : sorted) {
            if (line.quantity() <= 0) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Số lượng giữ hàng phải lớn hơn 0");
            }
            int updated = inventoryRepository.tryReserveStock(
                warehouse.getId(),
                line.variantId(),
                line.quantity(),
                Instant.now()
            );
            if (updated == 0) {
                int currentAvailable = inventoryRepository
                    .findByWarehouseIdAndVariantId(warehouse.getId(), line.variantId())
                    .map(InventoryEntity::getAvailableQuantity)
                    .orElse(0);
                throw new AppException(
                    ErrorCode.INSUFFICIENT_STOCK,
                    "Kho chỉ còn " + Math.max(0, currentAvailable) + " sản phẩm có thể bán"
                );
            }

            InventoryEntity saved = inventoryRepository
                .findByWarehouseIdAndVariantId(warehouse.getId(), line.variantId())
                .orElseThrow();

            saveMovement(
                saved,
                warehouse.getId(),
                line.variantId(),
                MovementType.RESERVE,
                0,
                saved.getOnHandQuantity(),
                saved.getOnHandQuantity(),
                reason + " (giữ +" + line.quantity() + ")",
                referenceType,
                referenceId
            );
            eventPublisher.publishEvent(new InventoryAdjustedEvent(
                saved.getId(),
                warehouse.getId(),
                line.variantId(),
                MovementType.RESERVE,
                0,
                saved.getOnHandQuantity(),
                saved.getAvailableQuantity(),
                reason
            ));
        }
    }

    @Override
    @Transactional
    public void releaseReservation(
        List<StockReservationLine> lines,
        String referenceType,
        String referenceId,
        String reason
    ) {
        if (lines == null || lines.isEmpty()) return;
        WarehouseEntity warehouse = defaultWarehouse();
        List<StockReservationLine> sorted = lines.stream()
            .sorted(Comparator.comparing(StockReservationLine::variantId))
            .toList();

        for (StockReservationLine line : sorted) {
            if (line.quantity() <= 0) continue;
            InventoryEntity current = inventoryRepository
                .findByWarehouseIdAndVariantId(warehouse.getId(), line.variantId())
                .orElse(null);
            if (current == null) continue;

            int releasable = Math.min(current.getReservedQuantity(), line.quantity());
            if (releasable <= 0) continue;

            int updated = inventoryRepository.tryReleaseReservation(
                warehouse.getId(),
                line.variantId(),
                releasable,
                Instant.now()
            );
            if (updated == 0) continue;

            InventoryEntity saved = inventoryRepository
                .findByWarehouseIdAndVariantId(warehouse.getId(), line.variantId())
                .orElseThrow();

            saveMovement(
                saved,
                warehouse.getId(),
                line.variantId(),
                MovementType.RELEASE,
                0,
                saved.getOnHandQuantity(),
                saved.getOnHandQuantity(),
                reason + " (nhả -" + releasable + ")",
                referenceType,
                referenceId
            );
            eventPublisher.publishEvent(new InventoryAdjustedEvent(
                saved.getId(),
                warehouse.getId(),
                line.variantId(),
                MovementType.RELEASE,
                0,
                saved.getOnHandQuantity(),
                saved.getAvailableQuantity(),
                reason
            ));
        }
    }

    @Override
    @Transactional
    public void commitReservedStock(
        List<StockReservationLine> lines,
        String referenceType,
        String referenceId,
        String reason
    ) {
        if (lines == null || lines.isEmpty()) return;
        WarehouseEntity warehouse = defaultWarehouse();
        List<StockReservationLine> sorted = lines.stream()
            .sorted(Comparator.comparing(StockReservationLine::variantId))
            .toList();

        for (StockReservationLine line : sorted) {
            if (line.quantity() <= 0) continue;
            int updated = inventoryRepository.tryCommitReserved(
                warehouse.getId(),
                line.variantId(),
                line.quantity(),
                Instant.now()
            );
            if (updated == 0) {
                throw new AppException(ErrorCode.NEGATIVE_STOCK_NOT_ALLOWED);
            }

            InventoryEntity saved = inventoryRepository
                .findByWarehouseIdAndVariantId(warehouse.getId(), line.variantId())
                .orElseThrow();
            int afterOnHand = saved.getOnHandQuantity();
            int beforeOnHand = afterOnHand + line.quantity();

            saveMovement(
                saved,
                warehouse.getId(),
                line.variantId(),
                MovementType.DEDUCT_RESERVED,
                -line.quantity(),
                beforeOnHand,
                afterOnHand,
                reason,
                referenceType,
                referenceId
            );
            eventPublisher.publishEvent(new InventoryAdjustedEvent(
                saved.getId(),
                warehouse.getId(),
                line.variantId(),
                MovementType.DEDUCT_RESERVED,
                -line.quantity(),
                afterOnHand,
                saved.getAvailableQuantity(),
                reason
            ));
        }
    }

    private void saveMovement(
        InventoryEntity inv,
        Long warehouseId,
        Long variantId,
        MovementType type,
        int delta,
        int beforeOnHand,
        int afterOnHand,
        String reason,
        String refType,
        String refId
    ) {
        AuthPrincipal actor = SecurityUtils.currentPrincipal().orElse(null);
        StockMovementEntity movement = new StockMovementEntity();
        movement.setInventoryId(inv.getId());
        movement.setWarehouseId(warehouseId);
        movement.setVariantId(variantId);
        movement.setMovementType(type);
        movement.setQuantityDelta(delta);
        movement.setBeforeOnHand(beforeOnHand);
        movement.setAfterOnHand(afterOnHand);
        movement.setReason(reason);
        movement.setReferenceType(refType);
        movement.setReferenceId(refId);
        movement.setActorUserId(actor != null ? actor.userId() : null);
        movement.setActorEmail(actor != null ? actor.email() : "SYSTEM");
        movementRepository.save(movement);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockMovementDto> listMovements(Long variantId, Pageable pageable) {
        Page<StockMovementEntity> page = variantId != null
            ? movementRepository.findByVariantIdOrderByCreatedAtDesc(variantId, pageable)
            : movementRepository.findAllByOrderByCreatedAtDesc(pageable);

        List<Long> variantIds = page.getContent().stream().map(StockMovementEntity::getVariantId).distinct().toList();
        Map<Long, VariantLookupDto> variants = catalogQueryService.findVariantsByIds(variantIds);

        return PageResponse.from(page.map(m -> {
            VariantLookupDto variant = variants.get(m.getVariantId());
            return new StockMovementDto(
                m.getId(),
                m.getWarehouseId(),
                m.getVariantId(),
                variant != null ? variant.sku() : "#" + m.getVariantId(),
                m.getMovementType(),
                m.getQuantityDelta(),
                m.getBeforeOnHand(),
                m.getAfterOnHand(),
                m.getReason(),
                m.getActorUserId(),
                m.getActorEmail(),
                m.getCreatedAt()
            );
        }));
    }

    @Transactional
    void initializeForNewVariant(Long variantId) {
        WarehouseEntity warehouse = defaultWarehouse();
        inventoryRepository.findByWarehouseIdAndVariantId(warehouse.getId(), variantId)
            .orElseGet(() -> inventoryRepository.save(createEmptyInventory(warehouse.getId(), variantId)));
    }

    private InventoryEntity createEmptyInventory(Long warehouseId, Long variantId) {
        InventoryEntity entity = new InventoryEntity();
        entity.setWarehouseId(warehouseId);
        entity.setVariantId(variantId);
        entity.setOnHandQuantity(0);
        entity.setReservedQuantity(0);
        return entity;
    }

    private int resolveDelta(MovementType type, Integer quantity) {
        if (quantity == null) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Số lượng không được để trống");
        }
        return switch (type) {
            case INBOUND -> {
                if (quantity <= 0) {
                    throw new AppException(ErrorCode.VALIDATION_ERROR, "Số lượng nhập kho phải lớn hơn 0");
                }
                yield quantity;
            }
            case OUTBOUND -> {
                if (quantity <= 0) {
                    throw new AppException(ErrorCode.VALIDATION_ERROR, "Số lượng xuất kho phải lớn hơn 0");
                }
                yield -quantity;
            }
            case ADJUSTMENT -> {
                if (quantity == 0) {
                    throw new AppException(ErrorCode.VALIDATION_ERROR, "Số lượng điều chỉnh phải khác 0");
                }
                yield quantity;
            }
            case RESERVE, RELEASE, DEDUCT_RESERVED ->
                throw new AppException(ErrorCode.BAD_REQUEST, "Loại biến động này chỉ dùng cho luồng đơn hàng");
        };
    }

    private WarehouseEntity defaultWarehouse() {
        return warehouseRepository.findByCode(DEFAULT_WAREHOUSE_CODE)
            .orElseThrow(() -> new AppException(ErrorCode.INTERNAL_ERROR, "Chưa cấu hình kho mặc định MAIN"));
    }

    private InventoryItemDto toItemDto(
        InventoryEntity inv,
        WarehouseEntity warehouse,
        VariantLookupDto variant
    ) {
        return new InventoryItemDto(
            inv.getId(),
            warehouse.getId(),
            warehouse.getCode(),
            inv.getVariantId(),
            variant != null ? variant.sku() : "",
            variant != null ? variant.productName() : "",
            variant != null ? variant.variantName() : "",
            inv.getOnHandQuantity(),
            inv.getReservedQuantity(),
            inv.getAvailableQuantity(),
            variant != null ? variant.variantStatus().name() : "",
            inv.getUpdatedAt()
        );
    }
}
