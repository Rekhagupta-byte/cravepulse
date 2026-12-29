-- =============================================================================
-- CravePulse V2 Development Seed Data
-- Development-only sample accounts (passwords: Password123 / Admin1234)
-- =============================================================================

INSERT INTO users (id, name, email, phone, password_hash, role, is_active) VALUES
(1, 'Aarav Sharma', 'customer@cravepulse.local', '9876543210', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E2jV1V7xK4r7l2r6m8w9zQ0yK1eG', 'CUSTOMER', TRUE),
(2, 'Meera Nair', 'owner@cravepulse.local', '9876543211', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E2jV1V7xK4r7l2r6m8w9zQ0yK1eG', 'RESTAURANT_OWNER', TRUE),
(3, 'Rohan Verma', 'delivery@cravepulse.local', '9876543212', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E2jV1V7xK4r7l2r6m8w9zQ0yK1eG', 'DELIVERY_PARTNER', TRUE),
(4, 'Platform Admin', 'admin@cravepulse.local', '9876543213', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5E2jV1V7xK4r7l2r6m8w9zQ0yK1eG', 'ADMIN', TRUE);

INSERT INTO addresses (id, user_id, label, line1, line2, city, state, postal_code, is_default) VALUES
(1, 1, 'Home', '42 Indiranagar 100ft Road', 'Near Metro Station', 'Bengaluru', 'Karnataka', '560038', TRUE),
(2, 1, 'Work', '88 Koramangala 4th Block', '3rd Floor, Tech Park', 'Bengaluru', 'Karnataka', '560034', FALSE);

INSERT INTO delivery_partners (id, user_id, vehicle_type, vehicle_number, approval_status, is_online, total_earnings) VALUES
(1, 3, 'SCOOTER', 'KA-01-CP-4021', 'APPROVED', TRUE, 1250.00);

INSERT INTO restaurants (id, owner_id, name, description, city, cuisine, address_line, approval_status, is_open, average_rating, total_ratings) VALUES
(1, 2, 'Spice Route Kitchen', 'Authentic North Indian curries, tandoor classics, and fragrant biryanis.', 'Bengaluru', 'North Indian', '14 Church Street, Shanthala Nagar', 'APPROVED', TRUE, 4.60, 24),
(2, 2, 'Bamboo Bowl', 'Fresh pan-Asian stir-fries, dim sum, and comforting ramen bowls.', 'Bengaluru', 'Asian', '27 Koramangala 5th Block', 'APPROVED', TRUE, 4.50, 18),
(3, 2, 'Napoli Crust', 'Wood-fired sourdough pizzas, handmade pastas, and tiramisu.', 'Mumbai', 'Italian', '9 Bandra West, Pali Hill', 'APPROVED', TRUE, 4.70, 31),
(4, 2, 'Burger Foundry', 'Smashed brioche burgers, loaded fries, and thick craft shakes.', 'Mumbai', 'American', '105 Lower Parel, High Street', 'APPROVED', TRUE, 4.40, 15),
(5, 2, 'Chai & Chaat', 'Crispy street chaat, masala chai, and regional tiffin favorites.', 'Delhi', 'Street Food', '61 Connaught Place, Outer Circle', 'APPROVED', TRUE, 4.80, 42);

INSERT INTO categories (id, restaurant_id, name, sort_order) VALUES
(1, 1, 'Tandoor & Mains', 1),
(2, 1, 'Biryani & Breads', 2),
(3, 2, 'Bowls & Noodles', 1),
(4, 2, 'Dim Sum & Sides', 2),
(5, 3, 'Wood-Fired Pizzas', 1),
(6, 3, 'Pasta & Desserts', 2),
(7, 4, 'Smash Burgers', 1),
(8, 4, 'Fries & Shakes', 2),
(9, 5, 'Street Chaat', 1),
(10, 5, 'Chai & Combos', 2);

-- 40 Menu Items (8 per restaurant)
INSERT INTO menu_items (id, restaurant_id, category_id, name, description, price, is_veg, is_available) VALUES
-- Spice Route Kitchen (1-8)
(1, 1, 1, 'Paneer Tikka Masala', 'Char-grilled cottage cheese simmered in spiced tomato gravy.', 290.00, TRUE, TRUE),
(2, 1, 1, 'Butter Chicken', 'Tender tandoori chicken in velvety fenugreek tomato butter sauce.', 340.00, FALSE, TRUE),
(3, 1, 1, 'Dal Makhani', 'Slow-simmered black lentils finished with cream and butter.', 240.00, TRUE, TRUE),
(4, 1, 1, 'Tandoori Chicken Half', 'Yogurt and spice marinated chicken roasted in clay oven.', 320.00, FALSE, TRUE),
(5, 1, 2, 'Hyderabadi Veg Biryani', 'Aromatic basmati rice layered with spiced vegetables and saffron.', 260.00, TRUE, TRUE),
(6, 1, 2, 'Chicken Dum Biryani', 'Classic slow-cooked dum biryani served with mirchi ka salan.', 330.00, FALSE, TRUE),
(7, 1, 2, 'Garlic Naan', 'Soft tandoor-baked flatbread brushed with roasted garlic butter.', 75.00, TRUE, TRUE),
(8, 1, 2, 'Gulab Jamun (2 pcs)', 'Warm cardamom-scented milk dumplings in saffron syrup.', 90.00, TRUE, TRUE),

-- Bamboo Bowl (9-16)
(9, 2, 3, 'Spicy Miso Ramen', 'Rich miso broth with ramen noodles, corn, bamboo shoots, and tofu.', 340.00, TRUE, TRUE),
(10, 2, 3, 'Chicken Teriyaki Bowl', 'Glazed grilled chicken over steamed jasmine rice and sesame greens.', 360.00, FALSE, TRUE),
(11, 2, 3, 'Pad Thai Veg', 'Wok-tossed flat rice noodles with tamarind, peanuts, and sprouts.', 280.00, TRUE, TRUE),
(12, 2, 3, 'Chilli Garlic Prawns Rice', 'Fiery wok-tossed prawns served with fragrant burnt garlic rice.', 410.00, FALSE, TRUE),
(13, 2, 4, 'Crystal Veg Dumplings (6 pcs)', 'Steamed translucent dumplings stuffed with water chestnut and shiitake.', 220.00, TRUE, TRUE),
(14, 2, 4, 'Chicken Gyoza (6 pcs)', 'Pan-seared Japanese dumplings with soy-chilli dipping sauce.', 250.00, FALSE, TRUE),
(15, 2, 4, 'Crispy Lotus Stem', 'Honey chilli glazed lotus stem tossed with toasted sesame.', 230.00, TRUE, TRUE),
(16, 2, 4, 'Matcha Cheesecake', 'Light Japanese-style cheesecake infused with ceremonial matcha.', 190.00, TRUE, TRUE),

-- Napoli Crust (17-24)
(17, 3, 5, 'Margherita DOP', 'San Marzano tomato sauce, fior di latte mozzarella, fresh basil.', 320.00, TRUE, TRUE),
(18, 3, 5, 'Pepperoni Classico', 'Wood-fired sourdough crust topped with crisp beef-free pepperoni.', 420.00, FALSE, TRUE),
(19, 3, 5, 'Truffle Mushroom Pizza', 'Roasted wild mushrooms, mozzarella, parmesan, and white truffle oil.', 440.00, TRUE, TRUE),
(20, 3, 5, 'BBQ Chicken Pizza', 'Smoky pulled chicken, red onions, cilantro, and aged cheddar.', 390.00, FALSE, TRUE),
(21, 3, 6, 'Penne Arrabbiata', 'Al dente penne in spicy garlic-chilli San Marzano tomato sauce.', 290.00, TRUE, TRUE),
(22, 3, 6, 'Chicken Alfredo Fettuccine', 'Creamy parmesan fettuccine with herb-roasted chicken strips.', 360.00, FALSE, TRUE),
(23, 3, 6, 'Garlic Herb Focaccia', 'Warm olive oil focaccia with sea salt and rosemary.', 160.00, TRUE, TRUE),
(24, 3, 6, 'Classic Tiramisu', 'Espresso-soaked ladyfingers layered with mascarpone cream.', 240.00, TRUE, TRUE),

-- Burger Foundry (25-32)
(25, 4, 7, 'Classic Crispy Veg Burger', 'Herb-crusted potato & cheese patty with house pickles and mayo.', 210.00, TRUE, TRUE),
(26, 4, 7, 'Double Smash Chicken Burger', 'Two seared chicken patties, melted cheddar, caramelized onions.', 290.00, FALSE, TRUE),
(27, 4, 7, 'Truffle Paneer Burger', 'Grilled paneer steak with truffle aioli and rocket leaves.', 260.00, TRUE, TRUE),
(28, 4, 7, 'Nashville Hot Chicken Burger', 'Spicy buttermilk fried chicken with slaw on toasted brioche.', 310.00, FALSE, TRUE),
(29, 4, 8, 'Peri Peri Fries', 'Crispy skin-on fries dusted with tangy peri peri spice.', 130.00, TRUE, TRUE),
(30, 4, 8, 'Loaded Cheese Fries', 'Golden fries topped with jalapeno cheese sauce and chives.', 170.00, TRUE, TRUE),
(31, 4, 8, 'Belgian Chocolate Shake', 'Thick dark chocolate milkshake topped with cocoa nibs.', 180.00, TRUE, TRUE),
(32, 4, 8, 'Salted Caramel Shake', 'Creamy vanilla bean shake swirled with salted caramel.', 180.00, TRUE, TRUE),

-- Chai & Chaat (33-40)
(33, 5, 9, 'Dilli Papdi Chaat', 'Crisp wafers, spiced potatoes, chilled yogurt, and tamarind chutney.', 140.00, TRUE, TRUE),
(34, 5, 9, 'Pani Puri Platter (8 pcs)', 'Crisp puris with mint-coriander water and sweet tamarind.', 110.00, TRUE, TRUE),
(35, 5, 9, 'Aloo Tikki Chole', 'Pan-seared potato patties served with spiced chickpeas and chutneys.', 160.00, TRUE, TRUE),
(36, 5, 9, 'Samosa Chaat', 'Crushed Punjabi samosas topped with curried peas and sev.', 150.00, TRUE, TRUE),
(37, 5, 10, 'Punjabi Samosa (2 pcs)', 'Flaky golden pastry filled with spiced potatoes and green peas.', 80.00, TRUE, TRUE),
(38, 5, 10, 'Mumbai Vada Pav', 'Spiced potato fritter in soft pav with dry garlic chutney.', 70.00, TRUE, TRUE),
(39, 5, 10, 'Adrak Masala Chai Flask', 'Hot brewed Assam tea infused with crushed ginger and cardamom.', 120.00, TRUE, TRUE),
(40, 5, 10, 'Bun Maska & Chai Combo', 'Soft toasted sweet bun slathered with butter and hot masala chai.', 130.00, TRUE, TRUE);
