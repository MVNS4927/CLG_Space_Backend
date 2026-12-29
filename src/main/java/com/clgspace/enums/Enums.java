package com.clgspace.enums;

public final class Enums {
    private Enums() {}
    public enum Department { CSE, ECE, EEE, MECHANICAL, CIVIL, IT, ARTS, LAW, OTHER }
    public enum UserStatus { PENDING_EMAIL, PENDING_VERIFICATION, ACTIVE, SUSPENDED }
    public enum OtpPurpose { REGISTER, RESET }
    public enum Category { ELECTRONICS, IOT_KITS, LAPTOPS_ACCESSORIES, ENGINEERING_EQUIPMENT, BOOKS, LAB_EQUIPMENT, ACADEMIC_MATERIALS, OTHERS }
    public enum Condition { NEW, LIKE_NEW, GOOD, FAIR }
    public enum ProductStatus { PENDING_APPROVAL, APPROVED, REJECTED, RESERVED, SOLD, ARCHIVED }
    public enum PurchaseStatus { PAYMENT_PENDING, PAYMENT_SUBMITTED, CONFIRMED, COMPLETED, CANCELLED }
    public enum PricingUnit { DAY(1), WEEK(7), MONTH(30); public final int days; PricingUnit(int d) { days = d; } }
    public enum ListingStatus { PENDING_APPROVAL, AVAILABLE, REJECTED, ARCHIVED }
    public enum BookingStatus { PAYMENT_PENDING, PAYMENT_UNDER_REVIEW, CONFIRMED, ACTIVE, RETURN_REQUESTED, RETURNED, OVERDUE, CANCELLED }
    public enum PaymentMethod { UPI, CASH }
    public enum PaymentStatus { PENDING, UNDER_REVIEW, APPROVED, REJECTED, CASH_PENDING, CASH_RECEIVED, REFUNDED }
    public enum PayoutStatus { PAYOUT_PENDING, PAID_OUT }
    public enum AppointmentType { PURCHASE_HANDOVER, RENTAL_COLLECTION, RENTAL_RETURN, WORKBOOK_COLLECTION, CASH_MEETING }
}
