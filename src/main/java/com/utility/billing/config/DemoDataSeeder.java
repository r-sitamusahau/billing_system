package com.utility.billing.config;

import com.utility.billing.entity.*;
import com.utility.billing.enums.*;
import com.utility.billing.repository.*;
import com.utility.billing.service.EmailService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Seeds demo users, customers, water meters, readings, and a bill for Fred Gisa (full E2E test).
 * Other customers use fake emails — only Fred receives real emails/notifications.
 */
@Component
@Order(2)
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements CommandLineRunner {

    private static final String FRED_USER_EMAIL = "fred.gisa@wasac.rw";
    private static final String FRED_CUSTOMER_EMAIL = "sitamusahauruth@gmail.com";
    private static final String DEFAULT_PASSWORD = "Customer@123";

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final MeterRepository meterRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final BillRepository billRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.existsByEmail(FRED_USER_EMAIL)) {
            log.info("Demo data already seeded ({} exists), skipping", FRED_USER_EMAIL);
            return;
        }

        log.info("Seeding demo data — Fred Gisa is the primary test customer (emails + notifications)");

        String encodedStaff = passwordEncoder.encode("Operator@123");
        String encodedFinance = passwordEncoder.encode("Finance@123");
        String encodedCustomer = passwordEncoder.encode(DEFAULT_PASSWORD);

        // ── Staff users ──
        User operator = saveUser("001", "Jean Operator", "operator@wasac.rw", "788111001",
                encodedStaff, Role.ROLE_OPERATOR);
        User finance = saveUser("002", "Marie Finance", "finance@wasac.rw", "788111002",
                encodedFinance, Role.ROLE_FINANCE);

        // ── Customer users (login accounts) ──
        User fredUser = saveUser("003", "Fred Gisa", FRED_USER_EMAIL, "788222003",
                encodedCustomer, Role.ROLE_CUSTOMER);
        User aliceUser = saveUser("004", "Alice Mukamana", "alice@fake.wasac", "788222004",
                encodedCustomer, Role.ROLE_CUSTOMER);
        User bobUser = saveUser("005", "Bob Niyonzima", "bob@fake.wasac", "788222005",
                encodedCustomer, Role.ROLE_CUSTOMER);
        User claireUser = saveUser("006", "Claire Uwimana", "claire@fake.wasac", "788222006",
                encodedCustomer, Role.ROLE_CUSTOMER);

        // ── Customer profiles (Fred uses real Gmail for bills/emails/notifications) ──
        Customer alice = saveCustomer("001", "Alice Mukamana", "1199880012345601",
                "alice@fake.wasac", "788333001", "KG 7 Ave, Kigali", aliceUser);
        Customer fred = saveCustomer("002", "Fred Gisa", "1199887766554433",
                FRED_CUSTOMER_EMAIL, "788333002", "KG 15 Ave, Kigali, Gasabo", fredUser);
        Customer bob = saveCustomer("003", "Bob Niyonzima", "1199880012345602",
                "bob@fake.wasac", "788333003", "KN 3 Rd, Kigali", bobUser);
        Customer claire = saveCustomer("004", "Claire Uwimana", "1199880012345603",
                "claire@fake.wasac", "788333004", "KK 10 St, Kigali", claireUser);

        // ── Water POSTPAID meters (one per customer) ──
        Meter aliceMeter = saveMeter("001", "WTR-KGL-ALICE-001", alice, BillingModel.POSTPAID);
        Meter fredMeter = saveMeter("002", "WTR-KGL-FRED-001", fred, BillingModel.POSTPAID);
        Meter bobMeter = saveMeter("003", "WTR-KGL-BOB-001", bob, BillingModel.POSTPAID);
        Meter claireMeter = saveMeter("004", "WTR-KGL-CLAIRE-001", claire, BillingModel.POSTPAID);

        // ── Meter readings (captured by operator) ──
        MeterReading fredReading = saveReading("001", fredMeter, operator,
                new BigDecimal("1000.00"), new BigDecimal("1150.00"),
                LocalDate.of(2024, 1, 31), 1, 2024);
        saveReading("002", aliceMeter, operator,
                new BigDecimal("500.00"), new BigDecimal("620.00"),
                LocalDate.of(2024, 1, 31), 1, 2024);
        saveReading("003", bobMeter, operator,
                new BigDecimal("2000.00"), new BigDecimal("2180.00"),
                LocalDate.of(2024, 2, 29), 2, 2024);
        saveReading("004", claireMeter, operator,
                new BigDecimal("800.00"), new BigDecimal("950.00"),
                LocalDate.of(2024, 3, 31), 3, 2024);

        // ── Fred: approved bill (trigger creates notification; emails go to sitamusahauruth@gmail.com) ──
        BigDecimal consumption = new BigDecimal("150.00");
        BigDecimal unitPrice = new BigDecimal("350.00");
        BigDecimal consumptionCharge = consumption.multiply(unitPrice);
        BigDecimal fixedCharge = new BigDecimal("2000.00");
        BigDecimal subtotal = consumptionCharge.add(fixedCharge);
        BigDecimal vat = subtotal.multiply(new BigDecimal("18"))
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(vat);

        Bill fredBill = Bill.builder()
                .id("001")
                .billNumber("BILL-FRED-JAN-2024")
                .customer(fred)
                .meter(fredMeter)
                .meterReading(fredReading)
                .billingMonth(1)
                .billingYear(2024)
                .consumptionAmount(consumption)
                .consumptionCharge(consumptionCharge)
                .unitPrice(unitPrice)
                .fixedCharge(fixedCharge)
                .vatAmount(vat)
                .penaltyAmount(BigDecimal.ZERO)
                .totalAmount(total)
                .amountPaid(BigDecimal.ZERO)
                .outstandingBalance(total)
                .status(BillStatus.APPROVED)
                .dueDate(LocalDate.of(2024, 3, 2))
                .approvedBy(finance)
                .build();
        billRepository.save(fredBill);
        // DB trigger inserts in-app notification; email mirrors the same exam message format
        emailService.sendBillGeneratedEmail(fred.getEmail(), fred.getFullName(), "January 2024", total);

        syncSequences();

        log.info("Demo seed complete. Fred Gisa: user={} customer=002 meter=002 bill=001", FRED_USER_EMAIL);
        log.info("Fred login: {} / {} | Bill emails → {}", FRED_USER_EMAIL, DEFAULT_PASSWORD, FRED_CUSTOMER_EMAIL);
        log.info("Operator: operator@wasac.rw / Operator@123 | Finance: finance@wasac.rw / Finance@123");
    }

    private User saveUser(String id, String fullName, String email, String phone,
                          String password, Role role) {
        User user = User.builder()
                .id(id)
                .fullName(fullName)
                .email(email)
                .countryCode("+250")
                .phoneNumber(phone)
                .password(password)
                .status(UserStatus.ACTIVE)
                .role(role)
                .build();
        return userRepository.save(user);
    }

    private Customer saveCustomer(String id, String fullName, String nationalId, String email,
                                  String phone, String address, User linkedUser) {
        Customer customer = Customer.builder()
                .id(id)
                .fullName(fullName)
                .nationalId(nationalId)
                .email(email)
                .countryCode("+250")
                .phoneNumber(phone)
                .address(address)
                .status(CustomerStatus.ACTIVE)
                .linkedUser(linkedUser)
                .build();
        return customerRepository.save(customer);
    }

    private Meter saveMeter(String id, String meterNumber, Customer customer, BillingModel billingModel) {
        Meter meter = Meter.builder()
                .id(id)
                .meterNumber(meterNumber)
                .meterType(MeterType.WATER)
                .installationDate(LocalDate.of(2023, 6, 1))
                .status(MeterStatus.ACTIVE)
                .billingModel(billingModel)
                .prepaidBalance(BigDecimal.ZERO)
                .customer(customer)
                .build();
        return meterRepository.save(meter);
    }

    private MeterReading saveReading(String id, Meter meter, User capturedBy,
                                     BigDecimal previous, BigDecimal current,
                                     LocalDate readingDate, int month, int year) {
        MeterReading reading = MeterReading.builder()
                .id(id)
                .meter(meter)
                .previousReading(previous)
                .currentReading(current)
                .consumption(current.subtract(previous))
                .readingDate(readingDate)
                .readingMonth(month)
                .readingYear(year)
                .capturedBy(capturedBy)
                .build();
        return meterReadingRepository.save(reading);
    }

    private void syncSequences() {
        setSequence("user_id_seq", 6);
        setSequence("customer_id_seq", 4);
        setSequence("meter_id_seq", 4);
        setSequence("reading_id_seq", 4);
        setSequence("bill_id_seq", 1);
        setSequence("payment_id_seq", 0);
        setSequence("notification_id_seq", 1);
    }

    private void setSequence(String name, long value) {
        entityManager.createNativeQuery("SELECT setval('" + name + "', " + value + ")").getSingleResult();
    }
}
