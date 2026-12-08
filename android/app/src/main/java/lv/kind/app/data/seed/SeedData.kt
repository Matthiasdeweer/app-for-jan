package lv.kind.app.data.seed

import lv.kind.app.domain.model.CommunityEvent
import lv.kind.app.domain.model.CookProfile
import lv.kind.app.domain.model.CookStatus
import lv.kind.app.domain.model.DemoStateSnapshot
import lv.kind.app.domain.model.EuAllergen
import lv.kind.app.domain.model.FulfilmentMode
import lv.kind.app.domain.model.MealListing
import lv.kind.app.domain.model.MealPublishStatus
import lv.kind.app.domain.model.Order
import lv.kind.app.domain.model.OrderItem
import lv.kind.app.domain.model.OrderReview
import lv.kind.app.domain.model.OrderStatus
import lv.kind.app.domain.model.OrderTimelineEvent
import lv.kind.app.domain.model.PointsTransaction
import lv.kind.app.domain.model.SafetyIncident
import lv.kind.app.domain.model.UserRole
import lv.kind.app.domain.model.VerificationChecklist
import lv.kind.app.domain.pricing.PricingCalculator
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object SeedData {

    val rigaZone: ZoneId = ZoneId.of("Europe/Riga")

    private fun futureSlot(daysAhead: Long, window: String): String {
        val date = ZonedDateTime.now(rigaZone).plusDays(daysAhead)
        val label = when (daysAhead) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        }
        return "$label · $window"
    }

    fun createInitialSnapshot(): DemoStateSnapshot {
        val cooks = listOf(
            CookProfile(
                id = "cook-olena",
                name = "Olena K.",
                cuisine = "Ukrainian",
                neighbourhood = "Āgenskalns",
                languages = listOf("Ukrainian", "English", "Some Latvian"),
                story = "Grandmother's Sunday recipes brought from Lviv to Āgenskalns. Everything is folded by hand in small batches for students missing home.",
                specialties = listOf("Varenyky", "Borscht", "Pampushky"),
                status = CookStatus.APPROVED,
                rating = 4.9,
                reviewCount = 128,
                supportsPickup = true,
                supportsDelivery = true,
                checklist = VerificationChecklist(
                    identityVerified = true,
                    pvdScopeSubmitted = true,
                    kitchenHygieneChecked = true,
                    allergenKnowledgePassed = true,
                    payoutDetailsVerified = true
                ),
                avatarColorHex = 0xFFF5DF79,
                initials = "OK"
            ),
            CookProfile(
                id = "cook-ilze",
                name = "Ilze B.",
                cuisine = "Latvian",
                neighbourhood = "Teika",
                languages = listOf("Latvian", "English"),
                story = "Retired schoolteacher sharing classic Latvian home cooking—warm grey peas, crispy potato pancakes, and summer beet soup.",
                specialties = listOf("Pelēkie zirņi", "Kartupeļu pankūkas", "Aukstā zupa"),
                status = CookStatus.APPROVED,
                rating = 4.8,
                reviewCount = 94,
                supportsPickup = true,
                supportsDelivery = true,
                checklist = VerificationChecklist(
                    identityVerified = true,
                    pvdScopeSubmitted = true,
                    kitchenHygieneChecked = true,
                    allergenKnowledgePassed = true,
                    payoutDetailsVerified = true
                ),
                avatarColorHex = 0xFFE7E1D5,
                initials = "IB"
            ),
            CookProfile(
                id = "cook-giulia",
                name = "Giulia R.",
                cuisine = "Italian",
                neighbourhood = "Centrs",
                languages = listOf("Italian", "English"),
                story = "Bologna-style slow-simmered ragù and fresh pasta made in Centrs using traditional family proportions.",
                specialties = listOf("Lasagne al ragù", "Pasta e fagioli", "Fresh tagliatelle"),
                status = CookStatus.APPROVED,
                rating = 4.9,
                reviewCount = 61,
                supportsPickup = true,
                supportsDelivery = true,
                checklist = VerificationChecklist(
                    identityVerified = true,
                    pvdScopeSubmitted = true,
                    kitchenHygieneChecked = true,
                    allergenKnowledgePassed = true,
                    payoutDetailsVerified = true
                ),
                avatarColorHex = 0xFFFF914D,
                initials = "GR"
            ),
            CookProfile(
                id = "cook-nino",
                name = "Nino G.",
                cuisine = "Georgian",
                neighbourhood = "Grīziņkalns",
                languages = listOf("Georgian", "Russian", "English"),
                story = "Supra hospitality from Tbilisi: warm cheese boats, walnut-spiced lobio, and handmade khinkali.",
                specialties = listOf("Khachapuri", "Lobio", "Khinkali"),
                status = CookStatus.UNDER_REVIEW,
                statusReason = "Pending demo admin verification of kitchen & PVD scope",
                rating = 4.7,
                reviewCount = 37,
                supportsPickup = true,
                supportsDelivery = true,
                checklist = VerificationChecklist(
                    identityVerified = true,
                    pvdScopeSubmitted = true,
                    kitchenHygieneChecked = false,
                    allergenKnowledgePassed = true,
                    payoutDetailsVerified = false
                ),
                avatarColorHex = 0xFFD9C7B2,
                initials = "NG"
            ),
            CookProfile(
                id = "cook-priya",
                name = "Priya S.",
                cuisine = "Indian",
                neighbourhood = "Purvciems",
                languages = listOf("Hindi", "English"),
                story = "Plant-based comfort dishes and fragrant rice bowls cooked with freshly toasted spices from family recipes.",
                specialties = listOf("Chana masala", "Dal tadka", "Paneer butter masala"),
                status = CookStatus.APPROVED,
                rating = 4.9,
                reviewCount = 112,
                supportsPickup = true,
                supportsDelivery = true,
                checklist = VerificationChecklist(
                    identityVerified = true,
                    pvdScopeSubmitted = true,
                    kitchenHygieneChecked = true,
                    allergenKnowledgePassed = true,
                    payoutDetailsVerified = true
                ),
                avatarColorHex = 0xFFB4FF54,
                initials = "PS"
            ),
            CookProfile(
                id = "cook-kemal",
                name = "Kemal A.",
                cuisine = "Turkish",
                neighbourhood = "Ķengarags",
                languages = listOf("Turkish", "English"),
                story = "Aegean student cooking—hearty red lentil soup and olive-oil braised aubergine shared on a student budget.",
                specialties = listOf("Mercimek çorbası", "İmam bayıldı"),
                status = CookStatus.SUBMITTED,
                statusReason = "New application awaiting admin review",
                rating = 4.6,
                reviewCount = 23,
                supportsPickup = true,
                supportsDelivery = false,
                checklist = VerificationChecklist(
                    identityVerified = true,
                    pvdScopeSubmitted = false,
                    kitchenHygieneChecked = false,
                    allergenKnowledgePassed = true,
                    payoutDetailsVerified = false
                ),
                avatarColorHex = 0xFFE6C89F,
                initials = "KA"
            )
        )

        val meals = listOf(
            // Olena (2)
            MealListing(
                id = "meal-varenyky",
                cookId = "cook-olena",
                title = "Varenyky with potato & fried onion",
                cuisine = "Ukrainian",
                description = "Hand-folded dumplings filled with creamy mashed potato and caramelised onion, served with cool sour cream.",
                portionSize = "340 g (10 pcs)",
                priceCents = 600,
                portionsAvailable = 7,
                ingredients = listOf("Wheat flour", "Potato", "Onion", "Sunflower oil", "Butter", "Sour cream", "Salt", "Black pepper"),
                allergens = listOf(EuAllergen.GLUTEN, EuAllergen.MILK),
                crossContactUnknown = false,
                dietaryTags = listOf("Vegetarian", "Under €7"),
                storageNotes = "Keep refrigerated at 2–4°C; consume within 24 hours.",
                reheatingNotes = "Pan-warm gently with a teaspoon of butter for 4–5 minutes or steam for 3 minutes.",
                nextSlotLabel = futureSlot(0, "17:30–19:00"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.9,
                reviewCount = 46,
                accentColorHex = 0xFFF5DF79,
                isFeatured = true
            ),
            MealListing(
                id = "meal-borscht",
                cookId = "cook-olena",
                title = "Borscht with garlic pampushky",
                cuisine = "Ukrainian",
                description = "Ruby-red beetroot and cabbage soup slow-simmered with herbs, paired with two soft garlic bread rolls.",
                portionSize = "450 ml + 2 rolls",
                priceCents = 650,
                portionsAvailable = 5,
                ingredients = listOf("Beetroot", "Cabbage", "Potato", "Carrot", "Celery", "Tomato paste", "Wheat flour", "Garlic", "Sour cream"),
                allergens = listOf(EuAllergen.GLUTEN, EuAllergen.MILK, EuAllergen.CELERY),
                crossContactUnknown = false,
                dietaryTags = listOf("Vegetarian", "Under €7"),
                storageNotes = "Refrigerate at 2–4°C; enjoy within 48 hours.",
                reheatingNotes = "Simmer soup on stove for 4 minutes; warm pampushky briefly in oven or pan.",
                nextSlotLabel = futureSlot(0, "18:00–19:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.9,
                reviewCount = 39,
                accentColorHex = 0xFFFF914D,
                isFeatured = true
            ),
            // Ilze (3)
            MealListing(
                id = "meal-pelekie-zirni",
                cookId = "cook-ilze",
                title = "Pelēkie zirņi ar speķi (grey peas with speck)",
                cuisine = "Latvian",
                description = "Traditional Latvian grey peas slow-cooked with smoked bacon and sweet fried onions, served with kefir.",
                portionSize = "380 g",
                priceCents = 550,
                portionsAvailable = 8,
                ingredients = listOf("Latvian grey peas", "Smoked pork speck", "Onion", "Kefir", "Salt", "Black pepper"),
                allergens = listOf(EuAllergen.MILK),
                crossContactUnknown = false,
                dietaryTags = listOf("Under €7", "High protein"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Warm in a covered pan with 1 tbsp water for 4 minutes; serve with cold kefir.",
                nextSlotLabel = futureSlot(1, "12:30–14:00"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.8,
                reviewCount = 34,
                accentColorHex = 0xFFE7E1D5,
                isFeatured = true
            ),
            MealListing(
                id = "meal-kartupelu-pankukas",
                cookId = "cook-ilze",
                title = "Kartupeļu pankūkas with sour cream",
                cuisine = "Latvian",
                description = "Golden, crisp grated potato pancakes made fresh to order with dill sour cream.",
                portionSize = "320 g (4 pcs)",
                priceCents = 500,
                portionsAvailable = 6,
                ingredients = listOf("Potato", "Egg", "Wheat flour", "Onion", "Rapeseed oil", "Sour cream", "Dill", "Salt"),
                allergens = listOf(EuAllergen.EGGS, EuAllergen.GLUTEN, EuAllergen.MILK),
                crossContactUnknown = false,
                dietaryTags = listOf("Vegetarian", "Under €7"),
                storageNotes = "Best eaten fresh; refrigerate up to 24 hours.",
                reheatingNotes = "Crisp in a dry skillet or air fryer for 3–4 minutes.",
                nextSlotLabel = futureSlot(0, "17:00–18:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.7,
                reviewCount = 28,
                accentColorHex = 0xFFF5DF79
            ),
            MealListing(
                id = "meal-auksta-zupa",
                cookId = "cook-ilze",
                title = "Aukstā zupa (cold pink beet soup)",
                cuisine = "Latvian",
                description = "Refreshing Latvian cold kefir and pickled beet soup with cucumber, dill, and boiled egg.",
                portionSize = "450 ml",
                priceCents = 500,
                portionsAvailable = 4,
                ingredients = listOf("Kefir", "Pickled beetroot", "Cucumber", "Boiled egg", "Spring onion", "Dill", "Mustard"),
                allergens = listOf(EuAllergen.MILK, EuAllergen.EGGS, EuAllergen.MUSTARD),
                crossContactUnknown = false,
                dietaryTags = listOf("Vegetarian", "Under €7", "Served cold"),
                storageNotes = "Keep chilled at 2–4°C; consume within 24 hours.",
                reheatingNotes = "Do not heat—stir gently and enjoy cold.",
                nextSlotLabel = futureSlot(1, "12:00–13:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.8,
                reviewCount = 21,
                accentColorHex = 0xFFFFB5C2
            ),
            // Giulia (2)
            MealListing(
                id = "meal-lasagne",
                cookId = "cook-giulia",
                title = "Lasagne al ragù",
                cuisine = "Italian",
                description = "Layered fresh egg pasta with 4-hour Bologna beef and pork ragù, velvety béchamel, and Parmigiano.",
                portionSize = "420 g",
                priceCents = 850,
                portionsAvailable = 3,
                ingredients = listOf("Egg pasta", "Beef & pork ragù", "Tomato", "Milk", "Butter", "Wheat flour", "Parmigiano", "Celery", "Carrot", "Onion"),
                allergens = listOf(EuAllergen.GLUTEN, EuAllergen.EGGS, EuAllergen.MILK, EuAllergen.CELERY),
                crossContactUnknown = false,
                dietaryTags = listOf("Chef specialty"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Cover with foil and bake at 180°C for 15 minutes, or microwave 3 minutes.",
                nextSlotLabel = futureSlot(0, "18:30–20:00"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.9,
                reviewCount = 37,
                accentColorHex = 0xFFFF914D,
                isFeatured = true
            ),
            MealListing(
                id = "meal-pasta-fagioli",
                cookId = "cook-giulia",
                title = "Pasta e fagioli",
                cuisine = "Italian",
                description = "Hearty northern Italian borlotti bean and ditalini pasta stew with rosemary and extra-virgin olive oil.",
                portionSize = "400 g",
                priceCents = 600,
                portionsAvailable = 6,
                ingredients = listOf("Ditalini pasta", "Borlotti beans", "Tomato", "Celery", "Carrot", "Onion", "Olive oil", "Rosemary"),
                allergens = listOf(EuAllergen.GLUTEN, EuAllergen.CELERY),
                crossContactUnknown = false,
                dietaryTags = listOf("Plant-based", "Under €7"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Warm gently on stovetop with a splash of water for 4 minutes.",
                nextSlotLabel = futureSlot(1, "17:30–19:00"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.8,
                reviewCount = 24,
                accentColorHex = 0xFFE7E1D5
            ),
            // Nino (3 - Pending cook by default)
            MealListing(
                id = "meal-khachapuri",
                cookId = "cook-nino",
                title = "Khachapuri Adjaruli",
                cuisine = "Georgian",
                description = "Boat-shaped yeast bread filled with melted sulguni-style cheese, topped with a runny egg yolk and butter.",
                portionSize = "380 g",
                priceCents = 700,
                portionsAvailable = 4,
                ingredients = listOf("Wheat flour", "Sulguni & mozzarella cheese", "Milk", "Egg", "Butter", "Yeast", "Salt"),
                allergens = listOf(EuAllergen.GLUTEN, EuAllergen.MILK, EuAllergen.EGGS),
                crossContactUnknown = false,
                dietaryTags = listOf("Vegetarian"),
                storageNotes = "Best enjoyed warm on collection; refrigerate up to 24 hours.",
                reheatingNotes = "Bake at 180°C for 5–6 minutes until cheese bubbles.",
                nextSlotLabel = futureSlot(1, "18:00–19:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.7,
                reviewCount = 19,
                accentColorHex = 0xFFF5DF79
            ),
            MealListing(
                id = "meal-lobio",
                cookId = "cook-nino",
                title = "Lobio with mchadi cornbread",
                cuisine = "Georgian",
                description = "Spiced red kidney bean stew finished with crushed walnuts and coriander, served with pan-baked cornbread.",
                portionSize = "390 g",
                priceCents = 600,
                portionsAvailable = 5,
                ingredients = listOf("Red kidney beans", "Walnuts", "Coriander", "Garlic", "Onion", "Cornmeal", "Blue fenugreek"),
                allergens = listOf(EuAllergen.NUTS),
                crossContactUnknown = false,
                dietaryTags = listOf("Plant-based", "Under €7"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Heat lobio in saucepan for 4 minutes; crisp mchadi in dry pan.",
                nextSlotLabel = futureSlot(1, "18:00–19:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.8,
                reviewCount = 14,
                accentColorHex = 0xFFD9C7B2
            ),
            MealListing(
                id = "meal-khinkali",
                cookId = "cook-nino",
                title = "Khinkali (6 pcs)",
                cuisine = "Georgian",
                description = "Juicy pleated Georgian dumplings with spiced beef & pork broth. Sold out for today's batch.",
                portionSize = "420 g (6 pcs)",
                priceCents = 800,
                portionsAvailable = 0, // Sold out seed item
                ingredients = listOf("Wheat flour", "Beef", "Pork", "Onion", "Cilantro", "Cumin", "Black pepper"),
                allergens = listOf(EuAllergen.GLUTEN),
                crossContactUnknown = false,
                dietaryTags = listOf("Batch favourite"),
                storageNotes = "Keep chilled; consume within 24 hours.",
                reheatingNotes = "Steam gently for 5 minutes so broth stays inside.",
                nextSlotLabel = futureSlot(2, "18:00–19:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.9,
                reviewCount = 22,
                accentColorHex = 0xFFE7E1D5
            ),
            // Priya (3)
            MealListing(
                id = "meal-chana-masala",
                cookId = "cook-priya",
                title = "Chana masala with basmati",
                cuisine = "Indian",
                description = "Tender chickpeas simmered in tangy tomato-ginger gravy with roasted garam masala and steamed basmati rice.",
                portionSize = "420 g",
                priceCents = 550,
                portionsAvailable = 9,
                ingredients = listOf("Chickpeas", "Tomato", "Onion", "Ginger", "Garlic", "Garam masala", "Basmati rice", "Coriander"),
                allergens = emptyList(),
                crossContactUnknown = true,
                dietaryTags = listOf("Plant-based", "Under €7"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Warm on stove or microwave 2.5 minutes with a sprinkle of water on the rice.",
                nextSlotLabel = futureSlot(0, "17:30–19:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.9,
                reviewCount = 48,
                accentColorHex = 0xFFB4FF54,
                isFeatured = true
            ),
            MealListing(
                id = "meal-dal-tadka",
                cookId = "cook-priya",
                title = "Dal tadka & jeera rice",
                cuisine = "Indian",
                description = "Creamy yellow lentils tempered with cumin, garlic, and Kashmiri chilli, paired with fragrant cumin rice.",
                portionSize = "400 g",
                priceCents = 500,
                portionsAvailable = 10,
                ingredients = listOf("Yellow lentils", "Basmati rice", "Cumin", "Garlic", "Turmeric", "Tomato", "Vegetable oil"),
                allergens = emptyList(),
                crossContactUnknown = true,
                dietaryTags = listOf("Plant-based", "Under €7"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Stir well and reheat in saucepan or microwave for 2–3 minutes.",
                nextSlotLabel = futureSlot(0, "17:30–19:30"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.8,
                reviewCount = 31,
                accentColorHex = 0xFFF5DF79
            ),
            MealListing(
                id = "meal-paneer-masala",
                cookId = "cook-priya",
                title = "Paneer butter masala & naan",
                cuisine = "Indian",
                description = "Soft cottage cheese cubes in rich cashew-tomato butter gravy with two warm tandoor-style naans.",
                portionSize = "430 g",
                priceCents = 900,
                portionsAvailable = 3,
                ingredients = listOf("Paneer", "Cashews", "Tomato", "Butter", "Cream", "Wheat flour", "Fenugreek leaves"),
                allergens = listOf(EuAllergen.MILK, EuAllergen.NUTS, EuAllergen.GLUTEN),
                crossContactUnknown = false,
                dietaryTags = listOf("Vegetarian"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Heat curry gently; warm naan on a dry skillet for 30 seconds each side.",
                nextSlotLabel = futureSlot(1, "18:00–20:00"),
                supportsPickup = true,
                supportsDelivery = true,
                rating = 4.9,
                reviewCount = 33,
                accentColorHex = 0xFFFF914D
            ),
            // Kemal (2 - Pending cook by default)
            MealListing(
                id = "meal-mercimek",
                cookId = "cook-kemal",
                title = "Mercimek çorbası (red lentil soup)",
                cuisine = "Turkish",
                description = "Velvety Turkish red lentil soup finished with mint oil, lemon wedge, and warm crusty bread.",
                portionSize = "420 ml + bread",
                priceCents = 500,
                portionsAvailable = 8,
                ingredients = listOf("Red lentils", "Onion", "Carrot", "Potato", "Tomato paste", "Mint", "Wheat bread"),
                allergens = listOf(EuAllergen.GLUTEN),
                crossContactUnknown = false,
                dietaryTags = listOf("Plant-based", "Under €7"),
                storageNotes = "Refrigerate at 2–4°C; consume within 48 hours.",
                reheatingNotes = "Simmer 3 minutes on stove; squeeze lemon before serving.",
                nextSlotLabel = futureSlot(1, "17:00–18:30"),
                supportsPickup = true,
                supportsDelivery = false,
                rating = 4.6,
                reviewCount = 15,
                accentColorHex = 0xFFF5DF79
            ),
            MealListing(
                id = "meal-imam-bayildi",
                cookId = "cook-kemal",
                title = "İmam bayıldı (stuffed aubergine)",
                cuisine = "Turkish",
                description = "Slow-braised Aegean aubergine stuffed with sweet caramelised onions, tomato, garlic, and parsley.",
                portionSize = "360 g",
                priceCents = 700,
                portionsAvailable = 4,
                ingredients = listOf("Aubergine", "Onion", "Tomato", "Garlic", "Olive oil", "Parsley"),
                allergens = emptyList(),
                crossContactUnknown = true,
                dietaryTags = listOf("Plant-based"),
                storageNotes = "Refrigerate at 2–4°C; delicious chilled or room temperature.",
                reheatingNotes = "Enjoy at room temperature or warm gently in oven at 160°C for 8 minutes.",
                nextSlotLabel = futureSlot(2, "17:00–18:30"),
                supportsPickup = true,
                supportsDelivery = false,
                rating = 4.7,
                reviewCount = 8,
                accentColorHex = 0xFFE7E1D5
            )
        )

        // Seed completed order + verified review so reviews are strictly tied to completed orders
        val varenykyPrice = PricingCalculator.calculate(600, FulfilmentMode.PICKUP)
        val lasagnePrice = PricingCalculator.calculate(850, FulfilmentMode.DELIVERY)

        val seededOrders = listOf(
            Order(
                id = "ord-seed-1001",
                referenceCode = "KND-1001",
                customerName = "Demo Student",
                cookId = "cook-olena",
                cookName = "Olena K.",
                items = listOf(
                    OrderItem(
                        mealId = "meal-varenyky",
                        mealTitle = "Varenyky with potato & fried onion",
                        cookId = "cook-olena",
                        unitPriceCents = 600,
                        quantity = 1
                    )
                ),
                fulfilmentMode = FulfilmentMode.PICKUP,
                slotLabel = "Yesterday · 18:00–19:00",
                pickupCode = "4829",
                foodSubtotalCents = varenykyPrice.foodSubtotalCents,
                discountCents = varenykyPrice.discountCents,
                serviceFeeCents = varenykyPrice.serviceFeeCents,
                deliveryFeeCents = varenykyPrice.deliveryFeeCents,
                customerTotalCents = varenykyPrice.customerTotalCents,
                commissionCents = varenykyPrice.commissionCents,
                cookEarningsCents = varenykyPrice.cookEarningsCents,
                status = OrderStatus.COMPLETED,
                batchReference = "BATCH-OLENA-01",
                createdAtIso = "2026-12-07T16:20:00+02:00",
                timeline = listOf(
                    OrderTimelineEvent(OrderStatus.RESERVED, "2026-12-07T16:20:00+02:00", UserRole.CUSTOMER, "Portion reserved"),
                    OrderTimelineEvent(OrderStatus.PAYMENT_AUTHORISED, "2026-12-07T16:20:05+02:00", UserRole.CUSTOMER, "Mock payment authorised"),
                    OrderTimelineEvent(OrderStatus.PENDING_COOK_ACCEPTANCE, "2026-12-07T16:20:06+02:00", UserRole.CUSTOMER, "Sent to Olena K."),
                    OrderTimelineEvent(OrderStatus.ACCEPTED, "2026-12-07T16:25:00+02:00", UserRole.COOK, "Accepted by cook"),
                    OrderTimelineEvent(OrderStatus.PREPARING, "2026-12-07T17:15:00+02:00", UserRole.COOK, "Freshly folded"),
                    OrderTimelineEvent(OrderStatus.READY, "2026-12-07T17:55:00+02:00", UserRole.COOK, "Ready for pickup"),
                    OrderTimelineEvent(OrderStatus.PICKUP_HANDOVER, "2026-12-07T18:10:00+02:00", UserRole.COOK, "Code 4829 verified"),
                    OrderTimelineEvent(OrderStatus.COMPLETED, "2026-12-07T18:10:05+02:00", UserRole.COOK, "Order completed")
                ),
                idempotencyKey = "seed-1001",
                reviewSubmitted = true,
                completionPointsAwarded = true
            ),
            Order(
                id = "ord-seed-1002",
                referenceCode = "KND-1002",
                customerName = "Demo Student",
                cookId = "cook-giulia",
                cookName = "Giulia R.",
                items = listOf(
                    OrderItem(
                        mealId = "meal-lasagne",
                        mealTitle = "Lasagne al ragù",
                        cookId = "cook-giulia",
                        unitPriceCents = 850,
                        quantity = 1
                    )
                ),
                fulfilmentMode = FulfilmentMode.DELIVERY,
                slotLabel = "2 days ago · 19:00–20:00",
                deliveryArea = "Centrs",
                deliveryAddress = "Brīvības iela 42 (Demo)",
                courierStatus = "Delivered (simulated)",
                foodSubtotalCents = lasagnePrice.foodSubtotalCents,
                discountCents = lasagnePrice.discountCents,
                serviceFeeCents = lasagnePrice.serviceFeeCents,
                deliveryFeeCents = lasagnePrice.deliveryFeeCents,
                customerTotalCents = lasagnePrice.customerTotalCents,
                commissionCents = lasagnePrice.commissionCents,
                cookEarningsCents = lasagnePrice.cookEarningsCents,
                status = OrderStatus.COMPLETED,
                batchReference = "BATCH-GIULIA-01",
                createdAtIso = "2026-12-06T17:40:00+02:00",
                timeline = listOf(
                    OrderTimelineEvent(OrderStatus.RESERVED, "2026-12-06T17:40:00+02:00", UserRole.CUSTOMER, "Portion reserved"),
                    OrderTimelineEvent(OrderStatus.PAYMENT_AUTHORISED, "2026-12-06T17:40:03+02:00", UserRole.CUSTOMER, "Mock payment authorised"),
                    OrderTimelineEvent(OrderStatus.PENDING_COOK_ACCEPTANCE, "2026-12-06T17:40:04+02:00", UserRole.CUSTOMER, "Sent to Giulia R."),
                    OrderTimelineEvent(OrderStatus.ACCEPTED, "2026-12-06T17:43:00+02:00", UserRole.COOK, "Accepted by cook"),
                    OrderTimelineEvent(OrderStatus.PREPARING, "2026-12-06T18:10:00+02:00", UserRole.COOK, "Baking in oven"),
                    OrderTimelineEvent(OrderStatus.READY, "2026-12-06T18:50:00+02:00", UserRole.COOK, "Packed for courier"),
                    OrderTimelineEvent(OrderStatus.COURIER_COLLECTED, "2026-12-06T19:02:00+02:00", UserRole.COOK, "Simulated courier collected"),
                    OrderTimelineEvent(OrderStatus.IN_TRANSIT, "2026-12-06T19:10:00+02:00", UserRole.COOK, "Courier in transit"),
                    OrderTimelineEvent(OrderStatus.COMPLETED, "2026-12-06T19:22:00+02:00", UserRole.COOK, "Delivered (simulated)")
                ),
                idempotencyKey = "seed-1002",
                reviewSubmitted = true,
                completionPointsAwarded = true
            )
        )

        val reviews = listOf(
            OrderReview(
                id = "rev-1001",
                orderId = "ord-seed-1001",
                mealId = "meal-varenyky",
                cookId = "cook-olena",
                authorName = "Mārtiņš L.",
                rating = 5,
                comment = "Just like Sunday dinner at home. Warm, generous portion and clear allergen labelling.",
                createdAtIso = "2026-12-07T19:00:00+02:00"
            ),
            OrderReview(
                id = "rev-1002",
                orderId = "ord-seed-1002",
                mealId = "meal-lasagne",
                cookId = "cook-giulia",
                authorName = "Elena V.",
                rating = 5,
                comment = "Rich ragù and still piping hot on arrival. Will definitely reorder.",
                createdAtIso = "2026-12-06T20:00:00+02:00"
            )
        )

        val events = listOf(
            CommunityEvent(
                id = "evt-ukrainian-table",
                title = "Ukrainian Sunday table",
                host = "Hosted by Olena K.",
                areaVenue = "Āgenskalns Community Kitchen (Demo)",
                dateTimeLabel = futureSlot(3, "17:00"),
                priceCents = 1200,
                totalSeats = 10,
                reservedSeats = 6,
                dietaryInfo = "Vegetarian option available · Contains gluten & milk",
                description = "A cosy shared Sunday dinner with borscht, varenyky, and stories from home."
            ),
            CommunityEvent(
                id = "evt-erasmus-supra",
                title = "Erasmus winter supra",
                host = "Hosted by Nino G. & KiND",
                areaVenue = "Centrs Student Hub (Demo)",
                dateTimeLabel = futureSlot(5, "18:30"),
                priceCents = 1500,
                totalSeats = 24,
                reservedSeats = 17,
                dietaryInfo = "Vegetarian & meat dishes · Contains gluten, milk, walnuts",
                description = "Georgian-style shared feast welcoming international students in Riga."
            ),
            CommunityEvent(
                id = "evt-fold-varenyky",
                title = "Fold your own varenyky & khinkali",
                host = "Hosted by Olena K. & Nino G.",
                areaVenue = "Ķīpsala Workshop Room (Demo)",
                dateTimeLabel = futureSlot(7, "16:00"),
                priceCents = 1000,
                totalSeats = 12,
                reservedSeats = 8,
                dietaryInfo = "Vegetarian filling available · Contains gluten",
                description = "Hands-on dumpling folding workshop—take home your own batch and new friends."
            ),
            CommunityEvent(
                id = "evt-swap-recipe",
                title = "Swap a recipe from home",
                host = "Hosted by Ilze B.",
                areaVenue = "Teika Neighbourhood Table (Demo)",
                dateTimeLabel = futureSlot(9, "18:00"),
                priceCents = 0,
                totalSeats = 30,
                reservedSeats = 14,
                dietaryInfo = "Free community gathering · Herbal tea provided",
                description = "Bring a handwritten recipe from your family and trade stories over warm tea."
            ),
            CommunityEvent(
                id = "evt-spice-careers",
                title = "Spice & careers: Indian dinner meetup",
                host = "Hosted by Priya S.",
                areaVenue = "Centrs Co-Dining Loft (Demo)",
                dateTimeLabel = futureSlot(11, "19:00"),
                priceCents = 800,
                totalSeats = 14,
                reservedSeats = 9,
                dietaryInfo = "100% Vegetarian · Plant-based options",
                description = "Relaxed dinner and informal career chat for students and young professionals."
            ),
            CommunityEvent(
                id = "evt-meet-cooks",
                title = "Meet the KiND cooks",
                host = "KiND Riga Team",
                areaVenue = "Āgenskalns Market Hall (Demo)",
                dateTimeLabel = futureSlot(14, "14:00"),
                priceCents = 0,
                totalSeats = 60,
                reservedSeats = 28,
                dietaryInfo = "Free open showcase · Tasting notes & allergen cards",
                description = "Say hello to Riga's home cooks, learn how KiND hygiene & allergen checks work."
            )
        )

        // Consistent opening ledger summing to exactly 320 points
        val openingLedger = listOf(
            PointsTransaction("pts-1", "Welcome to KiND Riga", 100, "2026-12-01T10:00:00+02:00"),
            PointsTransaction("pts-2", "Completed pickup: Varenyky (KND-1001)", 25, "2026-12-07T18:10:05+02:00", "ord-seed-1001"),
            PointsTransaction("pts-3", "Verified review: Varenyky", 20, "2026-12-07T19:00:00+02:00", "rev-1001"),
            PointsTransaction("pts-4", "Completed order: Lasagne (KND-1002)", 10, "2026-12-06T19:22:00+02:00", "ord-seed-1002"),
            PointsTransaction("pts-5", "Verified review: Lasagne", 20, "2026-12-06T20:00:00+02:00", "rev-1002"),
            PointsTransaction("pts-6", "First support of new cooks (2×)", 60, "2026-12-06T20:05:00+02:00"),
            PointsTransaction("pts-7", "Attended community recipe swap", 50, "2026-12-04T19:30:00+02:00"),
            PointsTransaction("pts-8", "Qualifying friend referral (completed)", 35, "2026-12-03T14:00:00+02:00")
        )

        val incidents = listOf(
            SafetyIncident(
                id = "inc-demo-1",
                orderId = "ord-seed-1002",
                cookId = "cook-giulia",
                reporterRole = UserRole.CUSTOMER,
                category = "Packaging seal check",
                description = "Tamper seal slightly loose on outer bag (food container intact). Logged for pilot QA.",
                status = "Open",
                createdAtIso = "2026-12-06T19:30:00+02:00"
            )
        )

        return DemoStateSnapshot(
            activeRole = UserRole.CUSTOMER,
            selectedArea = "All Riga",
            preferredMode = FulfilmentMode.PICKUP,
            cooks = cooks,
            meals = meals,
            favouriteMealIds = setOf("meal-varenyky", "meal-chana-masala"),
            followedCookIds = setOf("cook-olena"),
            cart = emptyList(),
            orders = seededOrders,
            reviews = reviews,
            communityEvents = events,
            pointsBalance = openingLedger.sumOf { it.pointsDelta }, // 320
            pointsLedger = openingLedger,
            safetyIncidents = incidents,
            activeCookId = "cook-olena",
            cookApplicationSubmitted = false,
            notifications = listOf("Demo mode active: all 3 roles share synchronized local state.")
        )
    }
}
