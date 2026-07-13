const stripe = Stripe('pk_test_51TrihWFMSFI8i5sc9ct1SDouzBjGCJyReGHj1Ys5agCVIsfCjDxhRlzGA86CgeekL9D9BINowUlavbiiBKy1dceZ00nJVfevxD');
const paymentButton = document.querySelector('#paymentButton');

paymentButton.addEventListener('click', () => {
 stripe.redirectToCheckout({
   sessionId: sessionId
 })
});