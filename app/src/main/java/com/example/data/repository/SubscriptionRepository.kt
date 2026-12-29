package com.example.data.repository

import com.example.data.local.SubscriptionDao
import com.example.data.model.Subscription
import kotlinx.coroutines.flow.Flow

class SubscriptionRepository(private val dao: SubscriptionDao) {

    val allSubscriptions: Flow<List<Subscription>> = dao.getAllSubscriptions()
    val activeSubscriptions: Flow<List<Subscription>> = dao.getActiveSubscriptions()

    suspend fun getSubscriptionById(id: Long): Subscription? {
        return dao.getSubscriptionById(id)
    }

    suspend fun insertSubscription(subscription: Subscription): Long {
        return dao.insertSubscription(subscription)
    }

    suspend fun insertAll(subscriptions: List<Subscription>): List<Long> {
        return dao.insertAll(subscriptions)
    }

    suspend fun updateSubscription(subscription: Subscription) {
        dao.updateSubscription(subscription)
    }

    suspend fun deleteSubscription(subscription: Subscription) {
        dao.deleteSubscription(subscription)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun getCount(): Int {
        return dao.getCount()
    }
}
