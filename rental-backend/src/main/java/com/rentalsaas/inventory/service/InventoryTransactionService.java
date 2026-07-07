package com.rentalsaas.inventory.service;

import com.rentalsaas.common.util.SecurityUtil;
import com.rentalsaas.inventory.dto.InventoryTransactionDTO;
import com.rentalsaas.inventory.entity.InventoryTransaction;
import com.rentalsaas.inventory.entity.Item;
import com.rentalsaas.inventory.entity.TransactionType;
import com.rentalsaas.inventory.repository.InventoryTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryTransactionService {

    private final InventoryTransactionRepository transactionRepository;
    private final SecurityUtil securityUtil;

    @Transactional(readOnly = true)
    public Page<InventoryTransactionDTO> getItemTransactions(UUID itemId, Pageable pageable) {
        return transactionRepository.findAllByItemId(itemId, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<InventoryTransactionDTO> getAllTransactions(Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return transactionRepository.findAllByOrganizationId(orgId, pageable)
                .map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<InventoryTransactionDTO> searchTransactions(UUID itemId, TransactionType type, Pageable pageable) {
        UUID orgId = securityUtil.getCurrentOrganizationId();
        return transactionRepository.searchTransactions(orgId, itemId, type, pageable)
                .map(this::toDTO);
    }

    @Transactional
    public void recordTransaction(Item item, TransactionType type, Integer quantity,
                                  Integer previousQuantity, Integer newQuantity,
                                  String reason, String referenceType, UUID referenceId) {
        InventoryTransaction transaction = InventoryTransaction.builder()
                .organization(item.getOrganization())
                .item(item)
                .transactionType(type)
                .quantity(quantity)
                .previousQuantity(previousQuantity)
                .newQuantity(newQuantity)
                .reason(reason)
                .referenceType(referenceType)
                .referenceId(referenceId)
                .createdBy(securityUtil.getCurrentUser())
                .build();

        transactionRepository.save(transaction);
        
        log.debug("Recorded {} transaction for item: {}, quantity: {}", 
                type, item.getName(), quantity);
    }

    private InventoryTransactionDTO toDTO(InventoryTransaction transaction) {
        return InventoryTransactionDTO.builder()
                .id(transaction.getId())
                .itemId(transaction.getItemId())
                .itemName(transaction.getItem() != null ? transaction.getItem().getName() : null)
                .itemSku(transaction.getItem() != null ? transaction.getItem().getSku() : null)
                .transactionType(transaction.getTransactionType())
                .quantity(transaction.getQuantity())
                .previousQuantity(transaction.getPreviousQuantity())
                .newQuantity(transaction.getNewQuantity())
                .reason(transaction.getReason())
                .referenceType(transaction.getReferenceType())
                .referenceId(transaction.getReferenceId())
                .createdAt(transaction.getCreatedAt())
                .createdByName(transaction.getCreatedBy() != null ? 
                        transaction.getCreatedBy().getFullName() : null)
                .build();
    }
}
