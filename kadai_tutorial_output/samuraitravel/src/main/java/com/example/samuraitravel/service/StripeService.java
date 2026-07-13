package com.example.samuraitravel.service;

import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.samuraitravel.form.ReservationRegisterForm;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.param.checkout.SessionRetrieveParams;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class StripeService {
	@Value("${stripe.api-key}")
	private String stripeApiKey;
	
	private final ReservationService reservationService;
	
	public StripeService(ReservationService reservationService) {
		this.reservationService = reservationService;
	}
	
	// セッションを作成し、Stripeに必要な情報を返す
	public String createStripeSession(String houseName, ReservationRegisterForm reservationRegisterForm, HttpServletRequest httpServletRequest) {
		
		Stripe.apiKey = stripeApiKey;
		// 現在アプリを開いているURL（例: http://localhost:8080/houses/1/reservations/confirm）を文字として取得する
		String requestUrl = new String(httpServletRequest.getRequestURL());
		
		// Stripeに送る「注文票（レジの設定内容）」を組み立て始める
		SessionCreateParams params =
			SessionCreateParams.builder()
				// 支払い方法として「クレジットカード」を受け付けるように設定
				.addPaymentMethodType(SessionCreateParams.PaymentMethodType.CARD)
				// 商品の具体的な中身（商品名や金額）を設定するエリアを開始
				.addLineItem(
					SessionCreateParams.LineItem.builder()
						// 料金に関するデータを設定する
						.setPriceData(
							SessionCreateParams.LineItem.PriceData.builder() 
								// 商品の名前に関するデータを設定する
								.setProductData(
									SessionCreateParams.LineItem.PriceData.ProductData.builder()
										// 商品名として「民宿の名前」をセット
										.setName(houseName)
										.build())
								// 商品の金額として「宿泊料金」をセット
								.setUnitAmount((long)reservationRegisterForm.getAmount())
								// 通貨単位を「jpy（日本円）」に設定
								.setCurrency("jpy")                                
								.build())
						// 数量を「1」に設定
						.setQuantity(1L)
						.build())
				
				// 支払いモードを「一回限りの支払い（単発決済）」に設定
				.setMode(SessionCreateParams.Mode.PAYMENT)
				// 決済が「成功」した時に、ユーザーを戻すアプリのURLを設定（予約一覧ページへ）
				.setSuccessUrl(requestUrl.replaceAll("/houses/[0-9]+/reservations/confirm", "") + "/reservations?reserved")
				// 決済を「キャンセル」した時に、ユーザーを戻すアプリのURLを設定（民宿詳細ページへ）
				.setCancelUrl(requestUrl.replace("/reservations/confirm", ""))
				
				// 決済完了後にアプリ側で使うための「メモ書き（メタデータ）」を設定するエリアを開始
				.setPaymentIntentData(
					SessionCreateParams.PaymentIntentData.builder()
						.putMetadata("houseId", reservationRegisterForm.getHouseId().toString()) // メモに「民宿のID」を書き込む
						.putMetadata("userId", reservationRegisterForm.getUserId().toString()) // メモに「ユーザーのID」を書き込む
						.putMetadata("checkinDate", reservationRegisterForm.getCheckinDate()) // メモに「チェックイン日」を書き込む
						.putMetadata("checkoutDate", reservationRegisterForm.getCheckoutDate()) // メモに「チェックアウト日」を書き込む
						.putMetadata("numberOfPeople", reservationRegisterForm.getNumberOfPeople().toString()) // メモに「宿泊人数」を書き込む
						.putMetadata("amount", reservationRegisterForm.getAmount().toString()) // メモに「合計金額」を書き込む
						.build())
				// 注文票の組み立てを完了する
				.build();
		
		try {
			// 完成した注文票をStripeに送信して、Stripeのサーバー上に決済レジ（セッション）を実際に作成する
			Session session = Session.create(params);
			// 作成された決済レジの「レジ番号（セッションID）」を取り出して、このメソッドの呼び出し元に返す
			return session.getId();
		} catch (StripeException e) {
			e.printStackTrace();
			return "";
		}
	}
	
	// セッションから予約情報を取得し、ReservationServiceクラスを介してデータベースに登録する  
	public void processSessionCompleted(Event event) {
		
		Optional<StripeObject> optionalStripeObject = event.getDataObjectDeserializer().getObject();
		optionalStripeObject.ifPresentOrElse(stripeObject -> {
			Session session = (Session)stripeObject;
			SessionRetrieveParams params = SessionRetrieveParams.builder().addExpand("payment_intent").build();
			
			try {
				session = Session.retrieve(session.getId(), params, null);
				Map<String, String> paymentIntentObject = session.getPaymentIntentObject().getMetadata();
				reservationService.create(paymentIntentObject);
			} catch (StripeException e) {
				e.printStackTrace();
			}
			System.out.println("予約一覧ページの登録処理が成功しました。");
			System.out.println("Stripe API Version: " + event.getApiVersion());
			System.out.println("stripe-java Version: " + Stripe.VERSION);
		},
		() -> {
			System.out.println("予約一覧ページの登録処理が失敗しました。");
			System.out.println("Stripe API Version: " + event.getApiVersion());
			System.out.println("stripe-java Version: " + Stripe.VERSION);
		});
	}
	
}
