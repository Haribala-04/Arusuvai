package com.arusuvai.integration;

import com.arusuvai.entity.DiningTable;
import com.arusuvai.entity.Restaurant;
import com.arusuvai.repository.DiningTableRepository;
import com.arusuvai.repository.RestaurantRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end API tests against the real Spring context, security filter chain and (H2, MySQL mode) database,
 * seeded with the demo data. Each test uses its own dates and fresh customers, so tests do not interfere.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    static final String OWNER1 = "owner1@arusuvai.com";     // owns "Madras Meals House"
    static final String OWNER2 = "owner2@arusuvai.com";     // owns "Nawab's Biryani House"
    static final String OWNER_PASSWORD = "Owner@123";
    static final String ADMIN = "admin@arusuvai.com";
    static final String ADMIN_PASSWORD = "Admin@123";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RestaurantRepository restaurantRepository;
    @Autowired DiningTableRepository tableRepository;

    Restaurant madras;      // hours 07:00-22:00, 90 min bookings, hourly slots
    Restaurant nawab;

    @BeforeEach
    void lookup() {
        madras = restaurantRepository.findAll().stream().filter(r -> r.getName().equals("Madras Meals House")).findFirst().orElseThrow();
        nawab = restaurantRepository.findAll().stream().filter(r -> r.getName().startsWith("Nawab")).findFirst().orElseThrow();
    }

    // ------------------------------------------------------------------ helpers

    ResultActions postJson(String url, Object body, String token) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    ResultActions putJson(String url, Object body, String token) throws Exception {
        var req = put(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    ResultActions getAs(String url, String token) throws Exception {
        var req = get(url);
        if (token != null) req.header("Authorization", "Bearer " + token);
        return mvc.perform(req);
    }

    String login(String email, String password) throws Exception {
        MvcResult r = postJson("/api/auth/login", Map.of("email", email, "password", password), null)
                .andExpect(status().isOk()).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.token");
    }

    /** Registers a brand-new customer and returns their token. */
    String newCustomer() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Test Customer");
        body.put("email", "c_" + UUID.randomUUID().toString().substring(0, 8) + "@test.com");
        body.put("password", "Passw0rdTest");
        MvcResult r = postJson("/api/auth/register", body, null).andExpect(status().isCreated()).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.token");
    }

    DiningTable table(Restaurant restaurant, String label) {
        return tableRepository.findByRestaurantIdOrderByLabelAsc(restaurant.getId()).stream()
                .filter(t -> t.getLabel().equals(label)).findFirst().orElseThrow();
    }

    Map<String, Object> booking(Restaurant restaurant, DiningTable table, LocalDate date, String time, int guests) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("restaurantId", restaurant.getId());
        body.put("tableId", table.getId());
        body.put("date", date.toString());
        body.put("time", time);
        body.put("guests", guests);
        return body;
    }

    long book(String token, Restaurant restaurant, DiningTable table, LocalDate date, String time, int guests) throws Exception {
        MvcResult r = postJson("/api/reservations", booking(restaurant, table, date, time, guests), token)
                .andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(r.getResponse().getContentAsString(), "$.id")).longValue();
    }

    // ------------------------------------------------------------------ authentication

    @Test
    void customerCanRegisterAndPasswordIsNeverReturned() throws Exception {
        Map<String, Object> body = Map.of("fullName", "Asha K", "email", "asha_" + UUID.randomUUID() + "@test.com",
                "password", "Secret123", "phone", "9876543210");
        postJson("/api/auth/register", body, null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(content().string(not(containsString("Secret123"))))
                .andExpect(content().string(not(containsString("password"))));
    }

    @Test
    void registrationRejectsDuplicateEmailWeakPasswordAndAdminRole() throws Exception {
        String email = "dup_" + UUID.randomUUID() + "@test.com";
        postJson("/api/auth/register", Map.of("fullName", "A", "email", email, "password", "Secret123"), null)
                .andExpect(status().isCreated());
        postJson("/api/auth/register", Map.of("fullName", "A", "email", email, "password", "Secret123"), null)
                .andExpect(status().isConflict());
        postJson("/api/auth/register", Map.of("fullName", "B", "email", "weak_" + UUID.randomUUID() + "@test.com", "password", "short"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        postJson("/api/auth/register", Map.of("fullName", "C", "email", "adm_" + UUID.randomUUID() + "@test.com",
                "password", "Secret123", "role", "ADMIN"), null)
                .andExpect(status().isForbidden());
    }

    @Test
    void loginWorksAndInvalidCredentialsAreRejected() throws Exception {
        postJson("/api/auth/login", Map.of("email", "customer@arusuvai.com", "password", "Customer@123"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("customer@arusuvai.com"));
        postJson("/api/auth/login", Map.of("email", "customer@arusuvai.com", "password", "wrong-password"), null)
                .andExpect(status().isUnauthorized());
        postJson("/api/auth/login", Map.of("email", "nobody@arusuvai.com", "password", "whatever1"), null)
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ discovery

    @Test
    void restaurantSearchFiltersSortsAndPaginates() throws Exception {
        mvc.perform(get("/api/restaurants").param("q", "biryani"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", hasItem("Nawab's Biryani House")));
        mvc.perform(get("/api/restaurants").param("location", "bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].city", not(hasItem("Adyar, Chennai"))))
                .andExpect(jsonPath("$.content[*].name", hasItem("Spice Route Kitchen")));
        mvc.perform(get("/api/restaurants").param("minPrice", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].priceLevel", not(hasItem(1))))
                .andExpect(jsonPath("$.content[*].priceLevel", not(hasItem(2))));
        mvc.perform(get("/api/restaurants").param("cuisine", "South Indian"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", hasItem("Madras Meals House")));
        mvc.perform(get("/api/restaurants").param("size", "3").param("sort", "price_low"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.totalPages", greaterThan(1)))
                .andExpect(jsonPath("$.content[0].priceLevel").value(1));
        mvc.perform(get("/api/restaurants").param("q", "zzz-no-such-place"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void restaurantDetailsAndMenuLoad() throws Exception {
        mvc.perform(get("/api/restaurants/" + madras.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Madras Meals House"))
                .andExpect(jsonPath("$.address").isNotEmpty())
                .andExpect(jsonPath("$.facilities", hasItem("Air Conditioning")))
                .andExpect(jsonPath("$.openingHours", hasSize(7)))
                .andExpect(jsonPath("$.images", hasSize(greaterThan(0))));
        mvc.perform(get("/api/restaurants/" + madras.getId() + "/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("South Indian")))
                .andExpect(jsonPath("$[0].items[0].price").isNumber());
        mvc.perform(get("/api/restaurants/999999"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.featured", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.popularDishes", hasSize(greaterThan(0))));
    }

    // ------------------------------------------------------------------ availability

    @Test
    void availabilityListsSlotsWithSuitableTablesAndValidatesInput() throws Exception {
        LocalDate date = LocalDate.now().plusDays(10);
        mvc.perform(get("/api/restaurants/" + madras.getId() + "/availability")
                        .param("date", date.toString()).param("guests", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.slots", hasSize(greaterThan(0))))
                // 4 guests -> the 2-seater tables must not be offered
                .andExpect(jsonPath("$.slots[0].tables[*].capacity", not(hasItem(2))));
        mvc.perform(get("/api/restaurants/" + madras.getId() + "/availability")
                        .param("date", LocalDate.now().minusDays(3).toString()).param("guests", "2"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/restaurants/" + madras.getId() + "/availability")
                        .param("date", date.toString()).param("guests", "0"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/restaurants/" + madras.getId() + "/availability")
                        .param("date", date.toString()).param("guests", "30"))
                .andExpect(status().isBadRequest());
        // bigger than any table (largest seats 8) -> no table offered in any slot
        mvc.perform(get("/api/restaurants/" + madras.getId() + "/availability")
                        .param("date", date.toString()).param("guests", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots[0].availableCount").value(0))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    // ------------------------------------------------------------------ booking rules

    @Test
    void customerCanBookAndTheTableDisappearsFromAvailability() throws Exception {
        String token = newCustomer();
        LocalDate date = LocalDate.now().plusDays(11);
        DiningTable t1 = table(madras, "T1");

        postJson("/api/reservations", booking(madras, t1, date, "19:00", 2), token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.tableLabel").value("T1"))
                .andExpect(jsonPath("$.startTime").value("19:00"))
                .andExpect(jsonPath("$.endTime").value("20:30"))
                .andExpect(jsonPath("$.restaurantName").value("Madras Meals House"));

        mvc.perform(get("/api/restaurants/" + madras.getId() + "/availability")
                        .param("date", date.toString()).param("guests", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots[?(@.time=='19:00')].tables[*].label", not(hasItem("T1"))));

        getAs("/api/reservations/my", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void sameTableAndSlotCannotBeBookedTwice() throws Exception {
        LocalDate date = LocalDate.now().plusDays(12);
        DiningTable t = table(madras, "T2");
        book(newCustomer(), madras, t, date, "19:00", 2);
        postJson("/api/reservations", booking(madras, t, date, "19:00", 2), newCustomer())
                .andExpect(status().isConflict());
    }

    @Test
    void overlappingPeriodsConflictButBackToBackBookingsAreFine() throws Exception {
        LocalDate date = LocalDate.now().plusDays(13);
        DiningTable t = table(madras, "T3");
        book(newCustomer(), madras, t, date, "12:00", 2);                         // 12:00 - 13:30
        postJson("/api/reservations", booking(madras, t, date, "13:00", 2), newCustomer())  // 13:00 - 14:30 overlaps
                .andExpect(status().isConflict());
        postJson("/api/reservations", booking(madras, t, date, "11:00", 2), newCustomer())  // 11:00 - 12:30 overlaps
                .andExpect(status().isConflict());
        postJson("/api/reservations", booking(madras, t, date, "14:00", 2), newCustomer())  // 14:00 - 15:30 free
                .andExpect(status().isCreated());
    }

    @Test
    void invalidBookingsAreRejectedByTheBackend() throws Exception {
        String token = newCustomer();
        DiningTable t1 = table(madras, "T1");       // seats 2
        LocalDate date = LocalDate.now().plusDays(14);

        // past date
        postJson("/api/reservations", booking(madras, t1, LocalDate.now().minusDays(3), "19:00", 2), token)
                .andExpect(status().isBadRequest());
        // more guests than the table seats
        postJson("/api/reservations", booking(madras, t1, date, "19:00", 3), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("seats at most 2")));
        // time that is not one of the restaurant's slots
        postJson("/api/reservations", booking(madras, t1, date, "19:30", 2), token)
                .andExpect(status().isBadRequest());
        // outside opening hours
        postJson("/api/reservations", booking(madras, t1, date, "03:00", 2), token)
                .andExpect(status().isBadRequest());
        // table of another restaurant
        postJson("/api/reservations", booking(madras, table(nawab, "T1"), date, "19:00", 2), token)
                .andExpect(status().isBadRequest());
        // missing fields
        postJson("/api/reservations", Map.of("restaurantId", madras.getId()), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").exists());
    }

    @Test
    void customerCannotHoldTwoOverlappingReservations() throws Exception {
        String token = newCustomer();
        LocalDate date = LocalDate.now().plusDays(15);
        book(token, madras, table(madras, "T1"), date, "19:00", 2);
        postJson("/api/reservations", booking(madras, table(madras, "T2"), date, "20:00", 2), token)
                .andExpect(status().isConflict());
    }

    @Test
    void cancellingReleasesTheTable() throws Exception {
        String owner = newCustomer();
        LocalDate date = LocalDate.now().plusDays(16);
        DiningTable t = table(madras, "T3");
        long id = book(owner, madras, t, date, "19:00", 2);

        // someone else cannot cancel it (and cannot even see it)
        String other = newCustomer();
        putJson("/api/reservations/" + id + "/cancel", Map.of(), other).andExpect(status().isNotFound());
        getAs("/api/reservations/" + id, other).andExpect(status().isNotFound());

        // the customer can
        putJson("/api/reservations/" + id + "/cancel", Map.of(), owner)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.canCancel").value(false));
        // cancelling twice is rejected
        putJson("/api/reservations/" + id + "/cancel", Map.of(), owner).andExpect(status().isBadRequest());

        // table is free again
        postJson("/api/reservations", booking(madras, t, date, "19:00", 2), other).andExpect(status().isCreated());
    }

    @Test
    void reservationCannotBeBookedWithoutLoginOrByNonCustomers() throws Exception {
        LocalDate date = LocalDate.now().plusDays(17);
        Map<String, Object> body = booking(madras, table(madras, "T4"), date, "19:00", 2);
        postJson("/api/reservations", body, null).andExpect(status().isUnauthorized());
        postJson("/api/reservations", body, login(OWNER1, OWNER_PASSWORD)).andExpect(status().isForbidden());
        postJson("/api/reservations", body, login(ADMIN, ADMIN_PASSWORD)).andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ owner

    @Test
    void ownerManagesOnlyTheirOwnReservations() throws Exception {
        String customer = newCustomer();
        String owner1 = login(OWNER1, OWNER_PASSWORD);
        String owner2 = login(OWNER2, OWNER_PASSWORD);
        LocalDate date = LocalDate.now().plusDays(18);
        long id = book(customer, madras, table(madras, "T5"), date, "19:00", 4);

        getAs("/api/owner/reservations?status=PENDING&size=100", owner1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) id)));
        getAs("/api/owner/reservations?size=100", owner2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) id))));

        // another restaurant's owner cannot touch it
        putJson("/api/owner/reservations/" + id + "/status", Map.of("status", "CONFIRMED"), owner2)
                .andExpect(status().isNotFound());
        // invalid transition
        putJson("/api/owner/reservations/" + id + "/status", Map.of("status", "COMPLETED"), owner1)
                .andExpect(status().isBadRequest());
        // approve
        putJson("/api/owner/reservations/" + id + "/status", Map.of("status", "CONFIRMED"), owner1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
        // a confirmed booking cannot go back to pending
        putJson("/api/owner/reservations/" + id + "/status", Map.of("status", "PENDING"), owner1)
                .andExpect(status().isBadRequest());
        // the customer sees the new status
        getAs("/api/reservations/" + id, customer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void rejectedReservationReleasesTheTable() throws Exception {
        String owner1 = login(OWNER1, OWNER_PASSWORD);
        LocalDate date = LocalDate.now().plusDays(19);
        DiningTable t = table(madras, "T6");
        long id = book(newCustomer(), madras, t, date, "19:00", 4);
        putJson("/api/owner/reservations/" + id + "/status", Map.of("status", "REJECTED"), owner1)
                .andExpect(status().isOk());
        postJson("/api/reservations", booking(madras, t, date, "19:00", 4), newCustomer())
                .andExpect(status().isCreated());
    }

    @Test
    void ownerDashboardShowsStatistics() throws Exception {
        getAs("/api/owner/dashboard", login(OWNER1, OWNER_PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasRestaurant").value(true))
                .andExpect(jsonPath("$.totalTables").value(9))
                .andExpect(jsonPath("$.totalReservations", greaterThan(0)))
                .andExpect(jsonPath("$.last7Days", hasSize(7)));
    }

    @Test
    void ownerCannotEditAnotherRestaurantButCanEditOwn() throws Exception {
        String owner1 = login(OWNER1, OWNER_PASSWORD);
        Map<String, Object> update = new LinkedHashMap<>();
        update.put("name", nawab.getName());
        update.put("address", nawab.getAddress());
        update.put("city", nawab.getCity());
        update.put("cuisine", nawab.getCuisine());
        update.put("priceLevel", nawab.getPriceLevel());
        putJson("/api/restaurants/" + nawab.getId(), update, owner1).andExpect(status().isForbidden());

        // PUT replaces the whole record, so send Madras's existing values back (keeps other tests independent)
        update.put("name", madras.getName());
        update.put("description", madras.getDescription());
        update.put("address", madras.getAddress());
        update.put("city", madras.getCity());
        update.put("cuisine", madras.getCuisine());
        update.put("priceLevel", madras.getPriceLevel());
        update.put("phone", madras.getPhone());
        update.put("facilities", java.util.Arrays.asList(madras.getFacilities().split(",")));
        update.put("reservationDurationMinutes", madras.getReservationDurationMinutes());
        update.put("slotIntervalMinutes", madras.getSlotIntervalMinutes());
        putJson("/api/restaurants/" + madras.getId(), update, owner1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Madras Meals House"));
    }

    @Test
    void ownerCanManageMenuItemsOfOwnRestaurantOnly() throws Exception {
        String owner1 = login(OWNER1, OWNER_PASSWORD);
        String owner2 = login(OWNER2, OWNER_PASSWORD);
        MvcResult menu = getAs("/api/owner/menu", owner1).andExpect(status().isOk()).andReturn();
        int categoryId = JsonPath.read(menu.getResponse().getContentAsString(), "$[0].id");

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("categoryId", categoryId);
        item.put("name", "Test Dosa");
        item.put("description", "Added by test");
        item.put("price", 99.50);
        MvcResult created = postJson("/api/menu", item, owner1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.available").value(true))
                .andReturn();
        int itemId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        item.put("name", "Hacked");
        putJson("/api/menu/" + itemId, item, owner2).andExpect(status().isForbidden());
        item.put("name", "Test Dosa Deluxe");
        item.put("price", -5);
        putJson("/api/menu/" + itemId, item, owner1).andExpect(status().isBadRequest());
        item.put("price", 120);
        putJson("/api/menu/" + itemId, item, owner1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Dosa Deluxe"));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/menu/" + itemId)
                        .header("Authorization", "Bearer " + owner1))
                .andExpect(status().isNoContent());
    }

    // ------------------------------------------------------------------ role restrictions

    @Test
    void customersCannotUseOwnerOrAdminFunctions() throws Exception {
        String customer = newCustomer();
        getAs("/api/owner/dashboard", customer).andExpect(status().isForbidden());
        getAs("/api/owner/reservations", customer).andExpect(status().isForbidden());
        getAs("/api/admin/dashboard", customer).andExpect(status().isForbidden());
        getAs("/api/admin/users", customer).andExpect(status().isForbidden());
        getAs("/api/admin/restaurants", customer).andExpect(status().isForbidden());
        getAs("/api/admin/reservations", customer).andExpect(status().isForbidden());
        postJson("/api/menu", Map.of("categoryId", 1, "name", "x", "price", 1), customer).andExpect(status().isForbidden());
    }

    @Test
    void ownersCannotUseAdminFunctionsAndAnonymousUsersAreUnauthorised() throws Exception {
        getAs("/api/admin/dashboard", login(OWNER1, OWNER_PASSWORD)).andExpect(status().isForbidden());
        getAs("/api/admin/dashboard", null).andExpect(status().isUnauthorized());
        getAs("/api/owner/dashboard", null).andExpect(status().isUnauthorized());
        getAs("/api/reservations/my", null).andExpect(status().isUnauthorized());
        getAs("/api/admin/dashboard", "not-a-real-token").andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanSeePlatformDataWithoutLeakingPasswords() throws Exception {
        String admin = login(ADMIN, ADMIN_PASSWORD);
        getAs("/api/admin/dashboard", admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRestaurants").value(8))
                .andExpect(jsonPath("$.totalOwners").value(8))
                .andExpect(jsonPath("$.totalCustomers", greaterThan(0)))
                .andExpect(jsonPath("$.reservationsLast7Days", hasSize(7)))
                .andExpect(jsonPath("$.recentUsers", hasSize(greaterThan(0))));
        getAs("/api/admin/users?role=OWNER&size=50", admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(8)))
                .andExpect(content().string(not(containsString("password"))));
        getAs("/api/admin/restaurants", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].ownerEmail").isNotEmpty());
        getAs("/api/admin/reservations", admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThan(0))));
    }

    @Test
    void deactivatedAccountsCannotLoginAndDeactivatedRestaurantsAreHidden() throws Exception {
        String admin = login(ADMIN, ADMIN_PASSWORD);

        String email = "temp_" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        MvcResult reg = postJson("/api/auth/register", Map.of("fullName", "Temp", "email", email, "password", "Secret123"), null)
                .andExpect(status().isCreated()).andReturn();
        int userId = JsonPath.read(reg.getResponse().getContentAsString(), "$.user.id");
        String token = JsonPath.read(reg.getResponse().getContentAsString(), "$.token");
        putJson("/api/admin/users/" + userId + "/active", Map.of("active", false), admin).andExpect(status().isOk());
        postJson("/api/auth/login", Map.of("email", email, "password", "Secret123"), null).andExpect(status().isForbidden());
        getAs("/api/reservations/my", token).andExpect(status().isUnauthorized()); // old token stops working immediately

        // restaurant visibility follows the active flag
        Restaurant tandoor = restaurantRepository.findAll().stream().filter(r -> r.getName().equals("Tandoor Tales")).findFirst().orElseThrow();
        putJson("/api/admin/restaurants/" + tandoor.getId() + "/active", Map.of("active", false), admin).andExpect(status().isOk());
        mvc.perform(get("/api/restaurants/" + tandoor.getId())).andExpect(status().isNotFound());
        putJson("/api/admin/restaurants/" + tandoor.getId() + "/active", Map.of("active", true), admin).andExpect(status().isOk());
        mvc.perform(get("/api/restaurants/" + tandoor.getId())).andExpect(status().isOk());
    }

    @Test
    void profileCanBeUpdatedAndPasswordChanged() throws Exception {
        String email = "prof_" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
        MvcResult reg = postJson("/api/auth/register", Map.of("fullName", "Old Name", "email", email, "password", "Secret123"), null)
                .andExpect(status().isCreated()).andReturn();
        String token = JsonPath.read(reg.getResponse().getContentAsString(), "$.token");

        putJson("/api/profile", Map.of("fullName", "New Name", "phone", "9998887776"), token)
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("New Name"));
        putJson("/api/profile/password", Map.of("currentPassword", "WrongOne1", "newPassword", "Another123"), token)
                .andExpect(status().isBadRequest());
        putJson("/api/profile/password", Map.of("currentPassword", "Secret123", "newPassword", "Another123"), token)
                .andExpect(status().isOk());
        postJson("/api/auth/login", Map.of("email", email, "password", "Secret123"), null).andExpect(status().isUnauthorized());
        postJson("/api/auth/login", Map.of("email", email, "password", "Another123"), null).andExpect(status().isOk());
    }
}
