package nl.restpartijen.app.pricing

import nl.restpartijen.app.core.network.ApiError
import nl.restpartijen.app.core.network.ApiResult
import nl.restpartijen.app.core.reservation.FakeReservationRepository
import nl.restpartijen.app.core.reservation.ReservationRepository
import nl.restpartijen.app.pricing.data.KtorProductDetailRepository
import nl.restpartijen.app.pricing.data.ProductDetailRepository
import nl.restpartijen.app.pricing.ui.ProductDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

// No platform module: Product detail only calls the API and needs no Android library;
// pricing is therefore not in the table of platform code in FTD §8.8.

/** Koin definitions of the pricing feature: its repositories and ViewModels (A-29). */
val pricingModule = module {
    // The repository is a singleton, because it has no state (A-29).
    single<ProductDetailRepository> { KtorProductDetailRepository(get()) }

    // TEMPORARY: replace with Stefan's real repository.
    single<ReservationRepository> { FakeReservationRepository(ApiResult.Failure(ApiError.Network)) }

    viewModel { (productId: Long) -> ProductDetailViewModel(productId, get(), get(), get()) }
}
