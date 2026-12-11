The shared domain core (GI-5). The only package of the server that every feature may import. It holds everything that two or more features need and the app does not:

| Kind | Contents |
|---|---|
| Value types | `Money`, `PriceBreakdown`, `PickupWindow`, `SupplierSummary` |
| Exceptions | `DomainException` with the six exceptions from §10.2, and `ConflictException` (issue #47) |
| Contracts | `ProductReader`, `ProductStatusUpdater`, `ProductView`, `PricedProduct`, `PriceProvider`, `ReservationMaintenance`, `SupplierIdLookup` (K-7) |

The enums that the app needs too, `Role`, `ProductStatus` (with the final status `REMOVED`, B-19), `ProductCategory` and `Allergen` (the fourteen from §9.8), are in the module `core` (`nl.restpartijen.core`), which the server and the app share (#154). So are the request and response models and `ErrorResponse`. A feature imports the root of `core` and its own package there (`nl.restpartijen.core.product` for F1, and so on), never the package of another feature (GI-5).

**What does not go in (decision 5.4):** implementations of contracts (they live with the feature that provides them), logic, and anything that only one feature uses (`ReservationStatus` belongs to F2; it is in `core` because it is part of `ReservationResponse`, the contract with the app).

**Ground rules:** no owner, except `Money` and `PriceBreakdown` (Lonneke) and `PickupWindow` (Eva); they live here because others need them. Every change goes through a pull request with two reviews. Adding is allowed; changing or removing needs agreement beforehand (decision 5.3), because a renamed enum value silently breaks the code of the other two developers. `shared` never imports a feature package.

A value type may guard its own rules (`Money` refuses a negative amount, `PickupWindow` checks that the start lies before the end). That is not domain logic. A calculation across several objects or over time, such as the discount tiers, belongs in a feature.

Owner: joint (GI-5)
