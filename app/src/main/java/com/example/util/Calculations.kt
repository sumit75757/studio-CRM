package com.example.util

import com.example.data.model.Accessory
import com.example.data.model.ExpenseItem
import com.example.data.model.Inquiry
import com.example.data.model.Order
import java.util.Calendar
import kotlin.math.roundToInt

data class OrderTotals(
    val totalOrderAmount: Double,
    val amountReceived: Double,
    val balanceDue: Double,
    val totalExpenses: Double,
    val netProfit: Double
)

data class MonthlyChartPoint(
    val monthKey: String,
    val label: String,
    val income: Double,
    val expenses: Double
)

data class PendingClientPayment(
    val orderId: String,
    val clientName: String,
    val eventDate: String,
    val balanceDue: Double,
    val totalOrderAmount: Double
)

data class PendingExpensePayment(
    val orderId: String,
    val expenseIndex: Int,
    val clientName: String,
    val eventDate: String,
    val category: String,
    val label: String,
    val paidTo: String,
    val amount: Double
)

data class DashboardMetrics(
    val openInquiries: Int = 0,
    val wonInquiries: Int = 0,
    val lostInquiries: Int = 0,
    val totalInquiries: Int = 0,
    val conversionRate: Int = 0,
    val pendingOrders: Int = 0,
    val confirmedOrders: Int = 0,
    val cancelledOrders: Int = 0,
    val totalIncome: Double = 0.0,
    val totalOrderExpenses: Double = 0.0,
    val totalAccessoriesExpenses: Double = 0.0,
    val netProfit: Double = 0.0,
    val monthlyChartData: List<MonthlyChartPoint> = emptyList(),
    val pendingClientPayments: List<PendingClientPayment> = emptyList(),
    val pendingExpensePayments: List<PendingExpensePayment> = emptyList()
)

data class AccessoryTotals(
    val thisMonth: Double = 0.0,
    val thisYear: Double = 0.0,
    val allTime: Double = 0.0
)

object Calculations {
    fun calculateOrderTotals(
        totalOrderAmount: Double,
        amountReceived: Double,
        expenses: List<ExpenseItem>
    ): OrderTotals {
        val totalExpenses = expenses.sumOf { it.amount }
        val balanceDue = totalOrderAmount - amountReceived
        val netProfit = totalOrderAmount - totalExpenses
        return OrderTotals(
            totalOrderAmount = totalOrderAmount,
            amountReceived = amountReceived,
            balanceDue = balanceDue,
            totalExpenses = totalExpenses,
            netProfit = netProfit
        )
    }

    fun computeDashboardMetrics(
        inquiries: List<Inquiry>,
        orders: List<Order>,
        accessories: List<Accessory>
    ): DashboardMetrics {
        val openInquiries = inquiries.count { it.status == "open" }
        val wonInquiries = inquiries.count { it.status == "closed-won" }
        val lostInquiries = inquiries.count { it.status == "closed-lost" }
        val decided = wonInquiries + lostInquiries
        val conversionRate = if (decided > 0) ((wonInquiries.toDouble() / decided) * 100.0).roundToInt() else 0

        val pendingOrders = orders.count { it.orderStatus == "pending" }
        val confirmedOrdersList = orders.filter { it.orderStatus == "confirmed" }
        val cancelledOrders = orders.count { it.orderStatus == "cancelled" }

        val totalIncome = confirmedOrdersList.sumOf { it.totalOrderAmount }
        val totalOrderExpenses = confirmedOrdersList.sumOf { it.totalExpenses }
        val totalAccessoriesExpenses = accessories.sumOf { it.amount }
        val netProfit = totalIncome - totalOrderExpenses - totalAccessoriesExpenses

        val monthlyMap = linkedMapOf<String, Pair<Double, Double>>()
        fun addMonth(key: String, incomeDelta: Double, expDelta: Double) {
            val prev = monthlyMap[key] ?: (0.0 to 0.0)
            monthlyMap[key] = (prev.first + incomeDelta) to (prev.second + expDelta)
        }

        confirmedOrdersList.forEach { order ->
            val key = Formatters.toMonthKey(order.eventDate, order.createdAt) ?: return@forEach
            addMonth(key, order.totalOrderAmount, order.totalExpenses)
        }
        accessories.forEach { acc ->
            val key = Formatters.toMonthKey(acc.purchaseDate, acc.createdAt) ?: return@forEach
            addMonth(key, 0.0, acc.amount)
        }

        val monthlyChartData = monthlyMap.entries
            .sortedBy { it.key }
            .map { (key, values) ->
                MonthlyChartPoint(
                    monthKey = key,
                    label = Formatters.formatMonthLabel(key),
                    income = values.first,
                    expenses = values.second
                )
            }

        val pendingClientPayments = confirmedOrdersList
            .filter { it.balanceDue > 0.0 }
            .map {
                PendingClientPayment(
                    orderId = it.id,
                    clientName = it.clientName,
                    eventDate = it.eventDate,
                    balanceDue = it.balanceDue,
                    totalOrderAmount = it.totalOrderAmount
                )
            }

        val pendingExpensePayments = buildList {
            confirmedOrdersList.forEach { order ->
                order.expenses.forEachIndexed { idx, exp ->
                    if (exp.paymentStatus == "pending") {
                        add(
                            PendingExpensePayment(
                                orderId = order.id,
                                expenseIndex = idx,
                                clientName = order.clientName,
                                eventDate = order.eventDate,
                                category = exp.category,
                                label = exp.label,
                                paidTo = exp.paidTo,
                                amount = exp.amount
                            )
                        )
                    }
                }
            }
        }

        return DashboardMetrics(
            openInquiries = openInquiries,
            wonInquiries = wonInquiries,
            lostInquiries = lostInquiries,
            totalInquiries = inquiries.size,
            conversionRate = conversionRate,
            pendingOrders = pendingOrders,
            confirmedOrders = confirmedOrdersList.size,
            cancelledOrders = cancelledOrders,
            totalIncome = totalIncome,
            totalOrderExpenses = totalOrderExpenses,
            totalAccessoriesExpenses = totalAccessoriesExpenses,
            netProfit = netProfit,
            monthlyChartData = monthlyChartData,
            pendingClientPayments = pendingClientPayments,
            pendingExpensePayments = pendingExpensePayments
        )
    }

    fun computeAccessoryTotals(accessories: List<Accessory>): AccessoryTotals {
        val now = Calendar.getInstance()
        val currentYear = now.get(Calendar.YEAR)
        val currentMonth = now.get(Calendar.MONTH)

        var thisMonth = 0.0
        var thisYear = 0.0
        var allTime = 0.0

        accessories.forEach { item ->
            allTime += item.amount
            val parsed = Formatters.parseDate(item.purchaseDate, item.createdAt) ?: return@forEach
            val cal = Calendar.getInstance().apply { time = parsed }
            if (cal.get(Calendar.YEAR) == currentYear) {
                thisYear += item.amount
                if (cal.get(Calendar.MONTH) == currentMonth) {
                    thisMonth += item.amount
                }
            }
        }

        return AccessoryTotals(
            thisMonth = thisMonth,
            thisYear = thisYear,
            allTime = allTime
        )
    }
}
