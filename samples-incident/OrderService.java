package com.example;

/**
 * Arquivo de exemplo com o bug do incidente (NPE ao aplicar cupom).
 * Fica fora de src/ para nao ser compilado pelo projeto.
 */
public class OrderService {

    private final CouponRepository coupons;

    public OrderService(CouponRepository coupons) {
        this.coupons = coupons;
    }

    public double checkout(Order order) {
        double total = order.subtotal();
        total = applyCoupon(total, order.couponCode());
        return total;
    }

    // Bug: busca o cupom e usa direto, sem checar se veio null
    // (cupom inexistente ou expirado) -> NullPointerException.
    private double applyCoupon(double total, String couponCode) {
        Coupon coupon = coupons.findByCode(couponCode);
        double discount = coupon.getDiscount();
        return total - discount;
    }
}
