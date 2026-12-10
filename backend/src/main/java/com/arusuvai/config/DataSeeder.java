package com.arusuvai.config;

import com.arusuvai.entity.DiningTable;
import com.arusuvai.entity.FoodCategory;
import com.arusuvai.entity.MenuItem;
import com.arusuvai.entity.Reservation;
import com.arusuvai.entity.ReservationStatus;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.entity.RestaurantImage;
import com.arusuvai.entity.RestaurantOpeningHour;
import com.arusuvai.entity.Role;
import com.arusuvai.entity.RoleName;
import com.arusuvai.entity.User;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.FoodCategoryRepository;
import com.arusuvai.repository.MenuItemRepository;
import com.arusuvai.repository.OpeningHourRepository;
import com.arusuvai.repository.ReservationRepository;
import com.arusuvai.repository.RestaurantImageRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.arusuvai.repository.RoleRepository;
import com.arusuvai.repository.UserRepository;
import com.arusuvai.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Start-up data:
 *  - always: the three roles
 *  - if ADMIN_EMAIL / ADMIN_PASSWORD are set: that admin account (when missing)
 *  - if app.seed.demo-data=true and the database has no users: demo accounts, restaurants, menus, tables, bookings
 * Demo passwords are BCrypt-hashed like any other. Turn demo data OFF (SEED_DEMO_DATA=false) in production.
 */
@Component
@Order(2)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    public static final String DEMO_ADMIN_EMAIL = "admin@arusuvai.com";
    public static final String DEMO_ADMIN_PASSWORD = "Admin@123";
    public static final String DEMO_OWNER_PASSWORD = "Owner@123";
    public static final String DEMO_CUSTOMER_EMAIL = "customer@arusuvai.com";
    public static final String DEMO_CUSTOMER_PASSWORD = "Customer@123";

    private static final String UNSPLASH = "https://images.unsplash.com/";
    private static final String SIZE = "?auto=format&fit=crop&w=1200&q=70";

    private final AppProperties props;
    private final Clock clock;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantImageRepository imageRepository;
    private final OpeningHourRepository hourRepository;
    private final FoodCategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final DiningTableRepository tableRepository;
    private final ReservationRepository reservationRepository;

    public DataSeeder(AppProperties props, Clock clock, RoleRepository roleRepository, UserRepository userRepository,
                      AuthService authService, RestaurantRepository restaurantRepository,
                      RestaurantImageRepository imageRepository, OpeningHourRepository hourRepository,
                      FoodCategoryRepository categoryRepository, MenuItemRepository menuItemRepository,
                      DiningTableRepository tableRepository, ReservationRepository reservationRepository) {
        this.props = props;
        this.clock = clock;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.authService = authService;
        this.restaurantRepository = restaurantRepository;
        this.imageRepository = imageRepository;
        this.hourRepository = hourRepository;
        this.categoryRepository = categoryRepository;
        this.menuItemRepository = menuItemRepository;
        this.tableRepository = tableRepository;
        this.reservationRepository = reservationRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (RoleName name : RoleName.values()) {
            if (roleRepository.findByName(name).isEmpty()) {
                roleRepository.save(new Role(name));
            }
        }
        boolean empty = userRepository.count() == 0;
        if (props.getSeed().isDemoData() && empty) {
            seedDemo();
        }
        String adminEmail = props.getSeed().getAdminEmail();
        String adminPassword = props.getSeed().getAdminPassword();
        if (adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank()
                && !userRepository.existsByEmailIgnoreCase(adminEmail)) {
            authService.createUser("Administrator", adminEmail, adminPassword, null, RoleName.ROLE_ADMIN);
            log.info("Created admin account {}", adminEmail);
        }
    }

    // ================================================================== demo data

    private record Item(String category, String name, String description, String price, boolean popular, String image) {
    }

    private record Demo(String name, String city, String address, String cuisine, int price, double rating,
                        String description, String phone, String facilities, String open, String close,
                        List<String> images, List<Item> menu) {
    }

    private static Item item(String category, String name, String description, String price, boolean popular, String image) {
        return new Item(category, name, description, price, popular, image == null ? null : UNSPLASH + image + SIZE);
    }

    private void seedDemo() {
        log.info("Seeding demo data (set SEED_DEMO_DATA=false to disable)");
        authService.createUser("Arusuvai Admin", DEMO_ADMIN_EMAIL, DEMO_ADMIN_PASSWORD, "9800000000", RoleName.ROLE_ADMIN);
        User customer = authService.createUser("Priya Raman", DEMO_CUSTOMER_EMAIL, DEMO_CUSTOMER_PASSWORD,
                "9811122233", RoleName.ROLE_CUSTOMER);

        List<Demo> demos = demoRestaurants();
        List<Restaurant> created = new ArrayList<>();
        for (int i = 0; i < demos.size(); i++) {
            User owner = authService.createUser("Owner " + demos.get(i).name(), "owner" + (i + 1) + "@arusuvai.com",
                    DEMO_OWNER_PASSWORD, "98000000" + (10 + i), RoleName.ROLE_OWNER);
            created.add(createRestaurant(demos.get(i), owner));
        }
        seedReservations(customer, created);
        log.info("Demo data ready. Logins: {} / {}, owner1@arusuvai.com / {}, {} / {}",
                DEMO_ADMIN_EMAIL, DEMO_ADMIN_PASSWORD, DEMO_OWNER_PASSWORD, DEMO_CUSTOMER_EMAIL, DEMO_CUSTOMER_PASSWORD);
    }

    private Restaurant createRestaurant(Demo d, User owner) {
        Restaurant r = new Restaurant();
        r.setName(d.name());
        r.setCity(d.city());
        r.setAddress(d.address());
        r.setCuisine(d.cuisine());
        r.setPriceLevel(d.price());
        r.setRating(d.rating());
        r.setDescription(d.description());
        r.setPhone(d.phone());
        r.setEmail(d.name().toLowerCase().replaceAll("[^a-z]", "") + "@example.com");
        r.setFacilities(d.facilities());
        r.setActive(true);
        r.setReservationDurationMinutes(90);
        r.setSlotIntervalMinutes(60);
        r.setOwner(owner);
        r = restaurantRepository.save(r);

        for (int i = 0; i < d.images().size(); i++) {
            RestaurantImage image = new RestaurantImage();
            image.setRestaurant(r);
            image.setUrl(UNSPLASH + d.images().get(i) + SIZE);
            image.setPrimaryImage(i == 0);
            imageRepository.save(image);
        }
        for (DayOfWeek day : DayOfWeek.values()) {
            RestaurantOpeningHour h = new RestaurantOpeningHour();
            h.setRestaurant(r);
            h.setDayOfWeek(day);
            h.setOpenTime(LocalTime.parse(d.open()));
            h.setCloseTime(LocalTime.parse(d.close()));
            h.setClosed(false);
            hourRepository.save(h);
        }

        // categories: the standard ones plus whatever the demo menu needs
        Map<String, FoodCategory> categories = new LinkedHashMap<>();
        List<String> names = new ArrayList<>(com.arusuvai.service.RestaurantService.DEFAULT_CATEGORIES);
        d.menu().forEach(m -> {
            if (!names.contains(m.category())) {
                names.add(m.category());
            }
        });
        for (String name : names) {
            FoodCategory c = new FoodCategory();
            c.setRestaurant(r);
            c.setName(name);
            categories.put(name, categoryRepository.save(c));
        }
        for (Item it : d.menu()) {
            MenuItem m = new MenuItem();
            m.setRestaurant(r);
            m.setCategory(categories.get(it.category()));
            m.setName(it.name());
            m.setDescription(it.description());
            m.setPrice(new BigDecimal(it.price()));
            m.setImageUrl(it.image());
            m.setPopular(it.popular());
            m.setAvailable(true);
            menuItemRepository.save(m);
        }

        int[] capacities = {2, 2, 2, 4, 4, 4, 6, 6, 8};
        for (int i = 0; i < capacities.length; i++) {
            DiningTable t = new DiningTable();
            t.setRestaurant(r);
            t.setLabel("T" + (i + 1));
            t.setCapacity(capacities[i]);
            t.setActive(true);
            tableRepository.save(t);
        }
        return r;
    }

    private void seedReservations(User customer, List<Restaurant> restaurants) {
        LocalDate today = LocalDate.now(clock);
        addReservation(customer, restaurants.get(0), "T1", today.minusDays(5), "13:00", 2, ReservationStatus.COMPLETED, null);
        addReservation(customer, restaurants.get(1), "T4", today.minusDays(2), "20:00", 4, ReservationStatus.COMPLETED, "Window seat please");
        addReservation(customer, restaurants.get(2), "T2", today.plusDays(2), "19:00", 2, ReservationStatus.CONFIRMED, "Anniversary dinner");
        addReservation(customer, restaurants.get(0), "T4", today.plusDays(4), "20:00", 4, ReservationStatus.PENDING, null);
        addReservation(customer, restaurants.get(3), "T5", today.plusDays(3), "12:30", 3, ReservationStatus.CANCELLED, null);
    }

    private void addReservation(User customer, Restaurant restaurant, String tableLabel, LocalDate date, String time,
                                int guests, ReservationStatus status, String request) {
        DiningTable table = tableRepository.findByRestaurantIdOrderByLabelAsc(restaurant.getId()).stream()
                .filter(t -> t.getLabel().equals(tableLabel)).findFirst().orElseThrow();
        Reservation r = new Reservation();
        r.setCustomer(customer);
        r.setRestaurant(restaurant);
        r.setDiningTable(table);
        r.setReservationDate(date);
        LocalTime start = LocalTime.parse(time);
        r.setStartTime(start);
        r.setEndTime(start.plusMinutes(restaurant.getReservationDurationMinutes()));
        r.setGuests(guests);
        r.setStatus(status);
        r.setSpecialRequest(request);
        reservationRepository.save(r);
    }

    private List<Demo> demoRestaurants() {
        String interior1 = "photo-1517248135467-4c7edcad34c4";
        String interior2 = "photo-1414235077428-338989a2e8c0";
        String interior3 = "photo-1555396273-367ea4eb4db5";
        String interior4 = "photo-1559339352-11d035aa65de";
        String curry = "photo-1565557623262-b51c2513a641";
        String indian = "photo-1585937421612-70a008356fbe";
        String biryani = "photo-1563379091339-03b21ab4a4f8";
        String dessert = "photo-1578985545062-69928b1d9587";
        String drink = "photo-1544145945-f90425340c7e";

        List<Demo> list = new ArrayList<>();

        list.add(new Demo("Madras Meals House", "T. Nagar, Chennai", "42, South Usman Road, T. Nagar, Chennai 600017",
                "South Indian", 1, 4.5,
                "A beloved family-run kitchen serving traditional banana-leaf meals, crisp dosas and filter coffee the way they are made in Chennai homes.",
                "04430001001", "Air Conditioning,Family Seating,Vegetarian Friendly,Parking", "07:00", "22:00",
                List.of(interior1, indian),
                List.of(
                        item("South Indian", "Ghee Podi Dosa", "Crisp dosa brushed with ghee and gunpowder spice.", "120", true, indian),
                        item("South Indian", "Mini Tiffin Platter", "Idli, vada, pongal and kesari with three chutneys.", "180", true, null),
                        item("South Indian", "Medu Vada (2 pc)", "Crunchy lentil doughnuts with sambar.", "70", false, null),
                        item("Starters", "Milagu Pepper Mushroom", "Wok-tossed mushrooms with crushed pepper.", "160", false, null),
                        item("Main Course", "Full Meals on Banana Leaf", "Unlimited rice, sambar, rasam, kootu, poriyal, curd and payasam.", "220", true, null),
                        item("Main Course", "Curd Rice with Pickle", "Cooling curd rice tempered with mustard and curry leaves.", "110", false, null),
                        item("Desserts", "Kesari", "Semolina sweet with saffron and cashews.", "60", false, dessert),
                        item("Beverages", "Filter Coffee", "Strong decoction coffee served in a steel tumbler.", "40", true, drink),
                        item("Beverages", "Jigarthanda", "Madurai-style chilled milk and almond gum dessert drink.", "90", false, null))));

        list.add(new Demo("Nawab's Biryani House", "Adyar, Chennai", "7, LB Road, Adyar, Chennai 600020",
                "Biryani, Mughlai", 2, 4.6,
                "Slow-cooked dum biryani layered with aged basmati and hand-ground masalas, plus kebabs fresh off the charcoal.",
                "04430001002", "Air Conditioning,Family Seating,Parking,Takeaway", "11:00", "23:00",
                List.of(biryani, interior2),
                List.of(
                        item("Biryani", "Chicken Dum Biryani", "Fragrant basmati layered with marinated chicken, sealed and slow cooked.", "290", true, biryani),
                        item("Biryani", "Mutton Biryani", "Tender mutton on the bone in classic dum style.", "380", true, null),
                        item("Biryani", "Veg Dum Biryani", "Seasonal vegetables and paneer with saffron rice.", "230", false, null),
                        item("Starters", "Chicken 65", "Spicy deep-fried chicken with curry leaves.", "220", true, null),
                        item("Starters", "Seekh Kebab", "Minced lamb skewers grilled over charcoal.", "260", false, null),
                        item("Main Course", "Butter Chicken", "Creamy tomato gravy with tandoori chicken.", "310", false, curry),
                        item("Desserts", "Shahi Tukda", "Fried bread in saffron rabri.", "130", false, dessert),
                        item("Beverages", "Rose Falooda", "Rose milk with vermicelli, basil seeds and ice cream.", "140", false, drink))));

        list.add(new Demo("Spice Route Kitchen", "Indiranagar, Bengaluru", "100 Feet Road, Indiranagar, Bengaluru 560038",
                "North Indian, Mughlai", 3, 4.7,
                "Contemporary North Indian dining with a clay-oven grill, a handcrafted cocktail-free mocktail bar and warm, candlelit interiors.",
                "08040001003", "Air Conditioning,Live Music,Valet Parking,Wi-Fi,Bar", "12:00", "23:00",
                List.of(interior3, curry, interior4),
                List.of(
                        item("North Indian", "Dal Makhani", "Black lentils simmered overnight with butter and cream.", "320", true, curry),
                        item("North Indian", "Paneer Lababdar", "Cottage cheese in a rich onion-tomato gravy.", "340", false, null),
                        item("Starters", "Tandoori Platter", "Chicken tikka, malai tikka, paneer tikka and seekh kebab.", "520", true, null),
                        item("Main Course", "Lamb Rogan Josh", "Kashmiri-style slow-cooked lamb curry.", "460", false, null),
                        item("Main Course", "Garlic Naan Basket", "Four oven-fresh naans with garlic and butter.", "180", false, null),
                        item("Desserts", "Gulab Jamun with Rabri", "Warm dumplings in saffron syrup with rabri.", "190", false, dessert),
                        item("Beverages", "Masala Chaas", "Spiced buttermilk with roasted cumin.", "90", false, drink))));

        list.add(new Demo("Coastal Catch", "ECR, Chennai", "112, East Coast Road, Neelankarai, Chennai 600115",
                "Seafood, Chettinad", 3, 4.4,
                "Sea-to-table seafood just minutes from the beach — fresh catch cooked in Chettinad, Kerala and Mangalorean styles.",
                "04430001004", "Air Conditioning,Sea View,Parking,Family Seating", "11:30", "22:30",
                List.of(interior4, interior2),
                List.of(
                        item("Starters", "Prawn Pepper Fry", "Prawns tossed with black pepper and curry leaves.", "340", true, null),
                        item("Starters", "Fish Fingers", "Crumb-fried fish with tartare sauce.", "280", false, null),
                        item("Main Course", "Chettinad Fish Curry", "Fiery tamarind and coconut curry with seer fish.", "420", true, curry),
                        item("Main Course", "Crab Masala", "Whole crab in a thick roasted-spice masala.", "560", false, null),
                        item("Biryani", "Prawn Biryani", "Seeraga samba rice cooked with prawns and masala.", "360", false, biryani),
                        item("Desserts", "Elaneer Payasam", "Tender coconut pudding.", "150", false, dessert),
                        item("Beverages", "Fresh Lime Soda", "Sweet, salted or mixed.", "70", false, drink))));

        list.add(new Demo("Chettinad Courtyard", "Anna Nagar, Madurai", "18, KK Nagar Main Road, Madurai 625020",
                "Chettinad, South Indian", 2, 4.8,
                "Set in a restored courtyard house, we serve authentic Chettinad recipes with hand-pounded masalas and kalpasi spice.",
                "04520001005", "Courtyard Seating,Air Conditioning,Parking,Family Seating", "11:00", "22:00",
                List.of(interior1, curry),
                List.of(
                        item("Main Course", "Chicken Chettinad", "Pepper-forward chicken curry with kalpasi.", "290", true, curry),
                        item("Main Course", "Mutton Kola Urundai", "Spiced mutton balls, fried golden.", "310", true, null),
                        item("South Indian", "Kothu Parotta", "Shredded parotta stir-fried with egg and salna.", "180", true, null),
                        item("South Indian", "Idiyappam with Coconut Milk", "String hoppers served with sweet coconut milk.", "110", false, null),
                        item("Starters", "Nandu Masala", "Crab masala fry, Chettinad style.", "330", false, null),
                        item("Desserts", "Paal Paniyaram", "Rice dumplings in sweet cardamom milk.", "100", false, dessert),
                        item("Beverages", "Rose Milk", "Chilled rose milk with basil seeds.", "60", false, drink))));

        list.add(new Demo("The Green Leaf Cafe", "RS Puram, Coimbatore", "27, DB Road, RS Puram, Coimbatore 641002",
                "Vegetarian, Cafe", 2, 4.3,
                "A garden cafe serving wholesome vegetarian plates, wood-fired pizzas and single-origin Coorg coffee.",
                "04220001006", "Garden Seating,Wi-Fi,Pet Friendly,Vegetarian Friendly,Parking", "08:00", "22:00",
                List.of(interior3, dessert),
                List.of(
                        item("Starters", "Hummus & Pita Plate", "House hummus with warm pita and crudites.", "190", false, null),
                        item("Main Course", "Wood-fired Margherita", "Tomato, basil and buffalo mozzarella.", "320", true, null),
                        item("Main Course", "Millet Buddha Bowl", "Foxtail millet, roasted veggies, tahini dressing.", "260", false, null),
                        item("South Indian", "Ragi Dosa", "Finger millet dosa with coconut chutney.", "130", false, null),
                        item("Desserts", "Chocolate Walnut Brownie", "Warm brownie with vanilla ice cream.", "170", true, dessert),
                        item("Beverages", "Coorg Cold Brew", "12-hour cold-brewed single-origin coffee.", "150", true, drink),
                        item("Beverages", "Masala Chai", "Ginger and cardamom tea.", "60", false, null))));

        list.add(new Demo("Tandoor Tales", "Anna Nagar, Chennai", "2nd Avenue, Anna Nagar, Chennai 600040",
                "North Indian, Chinese", 2, 4.2,
                "A lively family restaurant known for sizzling tandoori platters and Indo-Chinese favourites.",
                "04430001007", "Air Conditioning,Family Seating,Parking,Takeaway", "11:30", "23:00",
                List.of(interior2, curry),
                List.of(
                        item("Starters", "Paneer Tikka", "Marinated cottage cheese grilled in the tandoor.", "240", true, null),
                        item("Starters", "Chilli Chicken", "Indo-Chinese dry chicken with peppers.", "250", false, null),
                        item("North Indian", "Kadai Paneer", "Peppers and paneer in a spicy kadai masala.", "280", false, curry),
                        item("North Indian", "Butter Naan", "Soft naan brushed with butter.", "50", false, null),
                        item("Main Course", "Veg Hakka Noodles", "Wok-tossed noodles with vegetables.", "190", false, null),
                        item("Desserts", "Kulfi Falooda", "Pistachio kulfi on falooda.", "140", false, dessert),
                        item("Beverages", "Sweet Lassi", "Thick chilled lassi.", "80", false, drink))));

        list.add(new Demo("Saffron & Cream", "Koramangala, Bengaluru", "5th Block, Koramangala, Bengaluru 560095",
                "Desserts, Cafe", 2, 4.4,
                "A dessert lounge for sweet endings — cakes, gelato and Indian mithai reimagined, with a calm evening vibe.",
                "08040001008", "Air Conditioning,Wi-Fi,Vegetarian Friendly", "10:00", "23:00",
                List.of(dessert, interior4),
                List.of(
                        item("Desserts", "Rasmalai Cheesecake", "Cardamom cheesecake with rasmalai and pistachio.", "240", true, dessert),
                        item("Desserts", "Hot Chocolate Lava", "Molten chocolate cake with vanilla gelato.", "220", true, null),
                        item("Desserts", "Mango Kulfi Tart", "Buttery tart with mango kulfi.", "190", false, null),
                        item("Starters", "Loaded Nachos", "Corn chips with cheese, beans and salsa.", "210", false, null),
                        item("Beverages", "Saffron Latte", "Espresso with steamed saffron milk.", "170", false, drink),
                        item("Beverages", "Iced Mocha", "Chilled espresso with chocolate.", "180", false, null))));

        return list;
    }
}
