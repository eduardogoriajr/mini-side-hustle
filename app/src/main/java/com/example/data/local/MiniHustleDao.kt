package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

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

    @Query("SELECT * FROM sales ORDER BY timestamp DESC")
    fun observeAllSales(): Flow<List<SaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(sale: SaleEntity): Long

    @Delete
    suspend fun deleteSale(sale: SaleEntity)

    @Transaction
    suspend fun recordSaleAndDecrementStock(sale: SaleEntity): ProductEntity? {
        insertSale(sale)
        val pid = sale.productId ?: return null
        adjustProductStock(pid, -sale.quantity)
        return getProductById(pid)
    }

    @Transaction
    suspend fun deleteSaleAndOptionallyRestoreStock(sale: SaleEntity, restoreStock: Boolean) {
        deleteSale(sale)
        if (restoreStock && sale.productId != null) {
            adjustProductStock(sale.productId, sale.quantity)
        }
    }

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)
}
