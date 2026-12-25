package nl.restpartijen.app.product

import nl.restpartijen.app.product.data.KtorOpeningHoursRepository
import nl.restpartijen.app.product.data.KtorProductRepository
import nl.restpartijen.app.product.data.OpeningHoursRepository
import nl.restpartijen.app.product.data.ProductRepository
import nl.restpartijen.app.product.ui.SupplierOfferViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Koin definitions of the product feature: its repositories and ViewModels (A-29). */
val productModule = module {
    single<ProductRepository> { KtorProductRepository(get()) }
    single<OpeningHoursRepository> { KtorOpeningHoursRepository(get()) }
    viewModel { SupplierOfferViewModel(get(), get()) }
}
