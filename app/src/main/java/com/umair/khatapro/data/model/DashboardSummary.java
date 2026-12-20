package com.umair.khatapro.data.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardSummary {
    public double totalUdhaarReceivable;
    public double totalAdvancePayable;
    public double todaySales;
    public double todayExpenses;
    public double todayProfit;
    public double monthSales;
    public double monthExpenses;
    public double monthProfit;
    public double totalStockValue;
    public int totalCustomers;
    public int lowStockCount;
    public int highRiskCount;
    public int pendingSyncCount;
    public float[] last7DaysSales = new float[7];
    public float[] last7DaysExpenses = new float[7];
    public String[] last7DaysLabels = new String[7];
    public Map<String, Double> expensesByCategory = new LinkedHashMap<>();
    public List<Customer> topDebtors = new ArrayList<>();
    public List<Product> lowStockProducts = new ArrayList<>();
    public List<Product> slowMovingProducts = new ArrayList<>();
}
