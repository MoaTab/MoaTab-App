package com.moatab.app.billing

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.moatab.app.data.settings.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * 프리미엄 구매. 서버 없이 Play 에 물어보고, 마지막으로 확인한 값을 저장해 오프라인에서도 쓴다.
 * 개발용 빌드에는 결제 없이 켜 보는 시험 값이 따로 있다.
 */
@Singleton
class PremiumRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val settings: SettingsRepository,
) : PurchasesUpdatedListener {

    val debuggable: Boolean = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    val premium: Flow<Boolean> = combine(settings.premiumPurchased, settings.premiumTest) { bought, test ->
        bought || (test && debuggable)
    }

    private val _price = MutableStateFlow<String?>(null)

    /** Play 에서 읽은 가격. 상품을 못 읽으면 null 이고 살 수 없다. */
    val price: StateFlow<String?> = _price

    private val _loading = MutableStateFlow(true)

    /** 가격과 구매 내역을 읽는 중인지. */
    val loading: StateFlow<Boolean> = _loading

    private val _pending = MutableStateFlow(false)

    /** 편의점 결제처럼 아직 확인 중인 구매가 있는지. */
    val pending: StateFlow<Boolean> = _pending

    private var product: ProductDetails? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connecting = Mutex()

    private val client = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** 상품 가격과 구매 내역을 다시 읽는다. 읽지 못하면 저장해 둔 값을 그대로 둔다. */
    suspend fun refresh() {
        _loading.value = product == null
        try {
            read()
        } finally {
            _loading.value = false
        }
    }

    private suspend fun read() {
        if (!connect()) return
        val wanted = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PREMIUM_PRODUCT_ID)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        product = client.queryProductDetails(QueryProductDetailsParams.newBuilder().setProductList(listOf(wanted)).build())
            .productDetailsList?.firstOrNull()
        _price.value = product?.oneTimePurchaseOfferDetails?.formattedPrice
        val owned = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        )
        // 환불되면 내역에서 빠지므로, 제대로 읽었을 때는 없는 것도 저장한다.
        if (owned.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            settings.setPremiumPurchased(grant(owned.purchasesList))
        }
    }

    /** Play 결제 창을 띄운다. 띄우지 못하면 false. */
    fun buy(activity: Activity): Boolean {
        val details = product ?: return false
        val params = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()
        val result = client.launchBillingFlow(
            activity,
            BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(params)).build(),
        )
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        if (result.responseCode != BillingClient.BillingResponseCode.OK) return
        scope.launch { if (grant(purchases.orEmpty())) settings.setPremiumPurchased(true) }
    }

    /** 프리미엄 구매가 끝난 것이 있는지. 3일 안에 확인하지 않으면 Play 가 환불하므로 여기서 확인한다. */
    private suspend fun grant(purchases: List<Purchase>): Boolean {
        val mine = purchases.filter { PREMIUM_PRODUCT_ID in it.products }
        _pending.value = mine.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        val bought = mine.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        bought.filterNot { it.isAcknowledged }.forEach {
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build())
        }
        return bought.isNotEmpty()
    }

    private suspend fun connect(): Boolean = connecting.withLock {
        if (client.isReady) return true
        suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    if (continuation.isActive) continuation.resume(false)
                }
            })
        }
    }
}
