package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

sealed interface SaleRecordOutcome {
    data class InventorySaved(val updatedProduct: ProductEntity, val soldQty: Int) : SaleRecordOutcome
    data class CustomSaved(val itemName: String, val soldQty: Int) : SaleRecordOutcome
    data class OutOfStock(val productName: String, val unitLabel: String) : SaleRecordOutcome
    data class InsufficientStock(val productName: String, val available: Int, val unitLabel: String) : SaleRecordOutcome
    data class ProductNotFound(val productName: String) : SaleRecordOutcome
    data class InvalidSale(val message: String) : SaleRecordOutcome
}

@Dao
interface MiniHustleDao {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET stockQuantity = MAX(0, stockQuantity + :delta), updatedAt = :updatedAt WHERE id = :productId")
    suspend fun adjustProductStock(productId: Long, delta: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE products SET stockQuantity = stockQuantity - :qty, updatedAt = :updatedAt WHERE id = :productId AND stockQuantity >= :qty")
    suspend fun decrementProductStockIfAvailable(productId: Long, qty: Int, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("UPDATE products SET stockQuantity = MAX(0, :newStock), updatedAt = :updatedAt WHERE id = :productId")
    suspend fun setProductStock(productId: Long, newStock: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    fun observeAllSales(): Flow<List<SaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity): Long

    @Delete
    suspend fun deleteSale(sale: SaleEntity)

    @Transaction
    suspend fun recordSaleAndDecrementStock(sale: SaleEntity): SaleRecordOutcome {
        if (sale.quantity < 1) {
            return SaleRecordOutcome.InvalidSale("Quantity must be at least 1.")
        }
        val pid = sale.productId
        if (pid == null) {
            insertSale(sale)
            return SaleRecordOutcome.CustomSaved(sale.productName, sale.quantity)
        }
        val product = getProductById(pid) ?: return SaleRecordOutcome.ProductNotFound(sale.productName)
        if (product.stockQuantity <= 0) {
            return SaleRecordOutcome.OutOfStock(product.name, product.unitLabel)
        }
        if (sale.quantity > product.stockQuantity) {
            return SaleRecordOutcome.InsufficientStock(product.name, product.stockQuantity, product.unitLabel)
        }
        val rowsUpdated = decrementProductStockIfAvailable(pid, sale.quantity)
        if (rowsUpdated != 1) {
            val latest = getProductById(pid)
            return when {
                latest == null -> SaleRecordOutcome.ProductNotFound(sale.productName)
                latest.stockQuantity <= 0 -> SaleRecordOutcome.OutOfStock(latest.name, latest.unitLabel)
                else -> SaleRecordOutcome.InsufficientStock(latest.name, latest.stockQuantity, latest.unitLabel)
            }
        }
        insertSale(sale)
        val updated = getProductById(pid) ?: return SaleRecordOutcome.ProductNotFound(sale.productName)
        return SaleRecordOutcome.InventorySaved(updated, sale.quantity)
    }

    @Transaction
    suspend fun deleteSaleAndOptionallyRestoreStock(sale: SaleEntity, restoreStock: Boolean) {
        deleteSale(sale)
        if (restoreStock && sale.productId != null && getProductById(sale.productId) != null) {
            adjustProductStock(sale.productId, sale.quantity)
        }
    }

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Transaction
    suspend fun saveProductWithOptionalExpense(product: ProductEntity, expense: ExpenseEntity?): ProductEntity {
        val id = insertProduct(product)
        if (expense != null && expense.amount > 0.0) {
            insertExpense(expense)
        }
        return product.copy(id = if (product.id == 0L) id else product.id)
    }

    @Transaction
    suspend fun adjustStockWithOptionalExpense(
        productId: Long,
        delta: Int,
        expense: ExpenseEntity?,
        updatedAt: Long = System.currentTimeMillis()
    ): ProductEntity? {
        adjustProductStock(productId, delta, updatedAt)
        if (expense != null && expense.amount > 0.0) {
            insertExpense(expense)
        }
        return getProductById(productId)
    }

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)
}
