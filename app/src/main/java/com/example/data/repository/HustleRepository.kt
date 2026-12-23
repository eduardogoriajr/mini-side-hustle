package com.example.data.repository

import com.example.data.local.ExpenseEntity
import com.example.data.local.MiniHustleDao
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleRecordOutcome
import kotlinx.coroutines.flow.Flow

class HustleRepository(private val dao: MiniHustleDao) {
    val products: Flow<List<ProductEntity>> = dao.observeAllProducts()
    val sales: Flow<List<SaleEntity>> = dao.observeAllSales()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeAllExpenses()

    suspend fun saveProduct(product: ProductEntity): ProductEntity {
        val id = dao.insertProduct(product.copy(updatedAt = System.currentTimeMillis()))
        return product.copy(id = if (product.id == 0L) id else product.id)
    }

    suspend fun saveProductWithExpense(product: ProductEntity, expense: ExpenseEntity?): ProductEntity {
        return dao.saveProductWithOptionalExpense(
            product.copy(updatedAt = System.currentTimeMillis()),
            expense
        )
    }

    suspend fun updateProduct(product: ProductEntity) {
        dao.updateProduct(product.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProduct(product: ProductEntity) {
        dao.deleteProduct(product)
    }

    suspend fun adjustStock(productId: Long, delta: Int): ProductEntity? {
        dao.adjustProductStock(productId, delta)
        return dao.getProductById(productId)
    }

    suspend fun adjustStockWithExpense(productId: Long, delta: Int, expense: ExpenseEntity?): ProductEntity? {
        return dao.adjustStockWithOptionalExpense(productId, delta, expense)
    }

    suspend fun setStock(productId: Long, newStock: Int): ProductEntity? {
        dao.setProductStock(productId, newStock)
        return dao.getProductById(productId)
    }

    suspend fun recordSale(sale: SaleEntity): SaleRecordOutcome {
        return dao.recordSaleAndDecrementStock(sale)
    }

    suspend fun deleteSale(sale: SaleEntity, restoreStock: Boolean) {
        dao.deleteSaleAndOptionallyRestoreStock(sale, restoreStock)
    }

    suspend fun recordExpense(expense: ExpenseEntity): Long {
        return dao.insertExpense(expense)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        dao.deleteExpense(expense)
    }
}
