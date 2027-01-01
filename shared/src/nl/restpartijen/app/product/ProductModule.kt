package nl.restpartijen.app.product

import nl.restpartijen.app.core.applicationScopeName
import nl.restpartijen.app.product.data.KtorOpeningHoursRepository
import nl.restpartijen.app.product.data.KtorProductRepository
import nl.restpartijen.app.product.data.OpeningHoursRepository
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.app.product.ui.AddProductViewModel
import nl.restpartijen.app.product.ui.OpeningHoursViewModel
import nl.restpartijen.app.product.ui.SupplierOfferViewModel
import nl.restpartijen.app.product.ui.SupplierProductDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin definitions of the product feature: its repositories and ViewModels (A-29). */
val productModule = module {
    single<ProductRepository> { KtorProductRepository(get(), get(applicationScopeName)) }
    single<OpeningHoursRepository> { KtorOpeningHoursRepository(get()) }
    viewModel { SupplierOfferViewModel(get(), get()) }
    viewModel { (productId: Long) -> SupplierProductDetailViewModel(get(), get(), productId) }
    viewModel { OpeningHoursViewModel(get(), get()) }
    viewModel { AddProductViewModel(get(), get()) }
}
