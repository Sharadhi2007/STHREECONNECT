package com.sthreeconnect.config;

import com.sthreeconnect.entity.*;
import com.sthreeconnect.repository.*;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class DemoDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ShgGroupRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final ProductCategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderAllocationRepository allocationRepository;
    private final CartRepository cartRepository;
    private final PasswordEncoder passwordEncoder;

    private static final String DEMO_PASSWORD = "Demo@123";

    public DemoDataInitializer(
            UserRepository userRepository,
            ShgGroupRepository groupRepository,
            GroupMemberRepository memberRepository,
            ProductCategoryRepository categoryRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository,
            OrderAllocationRepository allocationRepository,
            CartRepository cartRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.allocationRepository = allocationRepository;
        this.cartRepository = cartRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        System.out.println("Starting SthreeConnect demo data setup...");

        // GROUP LEADERS
        User leader1 = createUser(
                "Ananya Rao", "leader1@sthreeconnect.demo",
                "9000000001", Role.GROUP_LEADER);

        User leader2 = createUser(
                "Meera Gowda", "leader2@sthreeconnect.demo",
                "9000000002", Role.GROUP_LEADER);

        // CUSTOMERS
        User customer1 = createUser(
                "Priya Sharma", "customer1@sthreeconnect.demo",
                "9000000007", Role.CUSTOMER);

        User customer2 = createUser(
                "Kavya Shetty", "customer2@sthreeconnect.demo",
                "9000000008", Role.CUSTOMER);

        // TWO SEPARATE SHG GROUPS
        ShgGroup group1 = createGroup(
                leader1,
                "Sakhi Craft Collective",
                "A women-led group creating handmade bags and decorative products.",
                "Hassan, Karnataka",
                "SAKHI1001");

        ShgGroup group2 = createGroup(
                leader2,
                "Shakti Handmade Collective",
                "A women-led group producing textiles and natural handmade products.",
                "Belur, Karnataka",
                "SHAKTI1002");

        // THREE MEMBERS UNDER EACH LEADER
        List<User> members1 = new ArrayList<>();
        members1.add(createMember("Nandini", "member1@sthreeconnect.demo",
                "9000000003", group1, "Bag Making"));
        members1.add(createMember("Deepa", "member2@sthreeconnect.demo",
                "9000000004", group1, "Embroidery"));
        members1.add(createMember("Lakshmi", "member3@sthreeconnect.demo",
                "9000000005", group1, "Handicrafts"));

        List<User> members2 = new ArrayList<>();
        members2.add(createMember("Asha", "member4@sthreeconnect.demo",
                "9000000006", group2, "Textile Work"));
        members2.add(createMember("Pooja", "member5@sthreeconnect.demo",
                "9000000009", group2, "Decorative Crafts"));
        members2.add(createMember("Divya", "member6@sthreeconnect.demo",
                "9000000010", group2, "Natural Products"));

        // PRODUCT CATEGORIES
        ProductCategory bags = createCategory("Handmade Bags");
        ProductCategory decor = createCategory("Home Decor");
        ProductCategory textiles = createCategory("Textiles");
        ProductCategory natural = createCategory("Natural Products");

        // GROUP 1 PRODUCTS
        Product bag1 = createProduct(group1, leader1, bags,
                "Handmade Jute Bag",
                "Eco-friendly handmade jute bag crafted by SHG members.",
                "450.00", 30);

        createProduct(group1, leader1, decor,
                "Decorative Wall Hanging",
                "Beautiful handcrafted wall decoration.",
                "350.00", 20);

        createProduct(group1, leader1, bags,
                "Traditional Fabric Purse",
                "Handmade fabric purse with traditional patterns.",
                "250.00", 25);

        // GROUP 2 PRODUCTS
        Product textile1 = createProduct(group2, leader2, textiles,
                "Handwoven Cotton Dupatta",
                "Soft handwoven cotton dupatta made by group members.",
                "650.00", 20);

        createProduct(group2, leader2, natural,
                "Natural Handmade Soap",
                "Handmade soap prepared using natural ingredients.",
                "120.00", 40);

        createProduct(group2, leader2, decor,
                "Handcrafted Table Decor",
                "Decorative handmade table accessory.",
                "300.00", 15);

        // CUSTOMER CARTS
        createCart(customer1);
        createCart(customer2);

        // SAMPLE ORDERS
        Order order1 = createOrder(
                "DEMO-ORD-001", customer1, group1,
                bag1, leader1, 12,
                "Hassan, Karnataka",
                "IN_PRODUCTION");

        Order order2 = createOrder(
                "DEMO-ORD-002", customer2, group2,
                textile1, leader2, 12,
                "Belur, Karnataka",
                "IN_PRODUCTION");

        // COLLABORATIVE ORDER ALLOCATIONS
        createAllocations(order1, leader1, members1);
        createAllocations(order2, leader2, members2);

        System.out.println("SthreeConnect demo data setup completed!");
    }

    private User createUser(
            String name, String email, String phone, Role role) {

        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> {
                    User user = new User();
                    user.setFullName(name);
                    user.setEmail(email);
                    user.setPhone(phone);
                    user.setPasswordHash(
                            passwordEncoder.encode(DEMO_PASSWORD));
                    user.setRole(role);
                    user.setIsActive(true);
                    return userRepository.save(user);
                });
    }

    private ShgGroup createGroup(
            User leader, String name, String description,
            String location, String code) {

        return groupRepository.findByLeaderId(leader.getId())
                .orElseGet(() -> {
                    ShgGroup group = new ShgGroup();
                    group.setName(name);
                    group.setDescription(description);
                    group.setLocation(location);
                    group.setRegistrationCode(code);
                    group.setLeader(leader);
                    group.setContactPhone(leader.getPhone());
                    group.setContactEmail(leader.getEmail());
                    return groupRepository.save(group);
                });
    }

    private User createMember(
            String name, String email, String phone,
            ShgGroup group, String specialty) {

        User member = createUser(name, email, phone, Role.SHG_MEMBER);

        if (memberRepository.findByUserId(member.getId()).isEmpty()) {
            GroupMember membership = new GroupMember();
            membership.setUser(member);
            membership.setGroup(group);
            membership.setStatus(MembershipStatus.APPROVED);
            membership.setSpecialty(specialty);
            membership.setDailyCapacity(10);
            membership.setJoinedAt(LocalDateTime.now());

            memberRepository.save(membership);
        }

        return member;
    }

    private ProductCategory createCategory(String name) {

        return categoryRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> {
                    ProductCategory category = new ProductCategory();
                    category.setName(name);
                    category.setDescription(
                            "Products made by SthreeConnect SHG groups.");
                    return categoryRepository.save(category);
                });
    }

    private Product createProduct(
            ShgGroup group, User creator, ProductCategory category,
            String name, String description, String price, int quantity) {

        for (Product existing :
                productRepository.findByGroupIdOrderByCreatedAtDesc(
                        group.getId())) {

            if (existing.getName().equalsIgnoreCase(name)) {
                return existing;
            }
        }

        Product product = new Product();
        product.setGroup(group);
        product.setCreatedBy(creator);
        product.setCategory(category);
        product.setName(name);
        product.setDescription(description);
        product.setPrice(new BigDecimal(price));
        product.setAvailableQuantity(quantity);

        return productRepository.save(product);
    }

    private void createCart(User customer) {

        if (cartRepository.findByCustomerId(customer.getId()).isEmpty()) {
            Cart cart = new Cart();
            cart.setCustomer(customer);
            cartRepository.save(cart);
        }
    }

    private Order createOrder(
            String orderNumber, User customer, ShgGroup group,
            Product product, User leader, int quantity,
            String address, String status) {

        return orderRepository.findByOrderNumber(orderNumber)
                .orElseGet(() -> {

                    BigDecimal subtotal = product.getPrice()
                            .multiply(BigDecimal.valueOf(quantity));

                    OrderItem item = new OrderItem();
                    item.setProduct(product);
                    item.setProductName(product.getName());
                    item.setQuantity(quantity);
                    item.setUnitPrice(product.getPrice());
                    item.setSubtotal(subtotal);

                    Order order = new Order();
                    order.setOrderNumber(orderNumber);
                    order.setCustomer(customer);
                    order.setGroup(group);
                    order.setTotalAmount(subtotal);
                    order.setStatus(OrderStatus.valueOf(status));
                    order.setShippingAddress(address);
                    order.setContactPhone(customer.getPhone());
                    order.setNotes("Sample collaborative demo order.");

                    item.setOrder(order);
                    order.setItems(new ArrayList<>(List.of(item)));

                    return orderRepository.save(order);
                });
    }

    private void createAllocations(
            Order order, User leader, List<User> members) {

        if (!allocationRepository
                .findByOrderIdOrderByCreatedAtAsc(order.getId()).isEmpty()) {
            return;
        }

        List<OrderItem> items =
                order.getItems();

        if (items.isEmpty()) {
            return;
        }

        OrderItem item = items.get(0);

        for (User member : members) {

            OrderAllocation allocation = new OrderAllocation();
            allocation.setOrder(order);
            allocation.setOrderItem(item);
            allocation.setMember(member);
            allocation.setAssignedBy(leader);
            allocation.setAssignedQuantity(4);
            allocation.setCompletedQuantity(1);
            allocation.setStatus(TaskStatus.IN_PROGRESS);
            allocation.setNotes("Demo task assigned to SHG member.");

            allocationRepository.save(allocation);
        }
    }
}