-- Sample data: the same destinations as demo/data.json, with fixed ids used by requests.http.

USE db_flight;
INSERT INTO flights (id,airline,flight_number,departure_city,arrival_city,departure_time,arrival_time,available_seats,price,currency,status) VALUES ('f0000000-0000-0000-0000-000000000001','Tunisair','TU716','Tunis','Paris','2027-07-10 08:00','2027-07-10 11:30','150','180','EUR','AVAILABLE');
INSERT INTO flights (id,airline,flight_number,departure_city,arrival_city,departure_time,arrival_time,available_seats,price,currency,status) VALUES ('f0000000-0000-0000-0000-000000000002','Turkish Airlines','TK662','Tunis','Istanbul','2027-07-15 13:15','2027-07-15 17:45','120','220','EUR','AVAILABLE');
INSERT INTO flights (id,airline,flight_number,departure_city,arrival_city,departure_time,arrival_time,available_seats,price,currency,status) VALUES ('f0000000-0000-0000-0000-000000000003','ITA Airways','AZ865','Tunis','Rome','2027-07-20 09:40','2027-07-20 11:00','2','130','EUR','AVAILABLE');

USE db_hotel;
INSERT INTO hotels (id,name,city,country,address,stars,status) VALUES ('b0000000-0000-0000-0000-000000000001','Hotel Lumiere','Paris','France','12 Rue de Rivoli','4','ACTIVE');
INSERT INTO rooms (id,hotel_id,room_type,price_per_night,currency,capacity,available_rooms) VALUES ('a0000000-0000-0000-0000-000000000001','b0000000-0000-0000-0000-000000000001','double','110','EUR','2','20');
INSERT INTO hotels (id,name,city,country,address,stars,status) VALUES ('b0000000-0000-0000-0000-000000000002','Bosphorus Palace','Istanbul','Turkey','5 Istiklal Avenue','5','ACTIVE');
INSERT INTO rooms (id,hotel_id,room_type,price_per_night,currency,capacity,available_rooms) VALUES ('a0000000-0000-0000-0000-000000000002','b0000000-0000-0000-0000-000000000002','double','95','EUR','2','15');
INSERT INTO hotels (id,name,city,country,address,stars,status) VALUES ('b0000000-0000-0000-0000-000000000003','Albergo Roma','Rome','Italy','30 Via del Corso','3','ACTIVE');
INSERT INTO rooms (id,hotel_id,room_type,price_per_night,currency,capacity,available_rooms) VALUES ('a0000000-0000-0000-0000-000000000003','b0000000-0000-0000-0000-000000000003','double','80','EUR','2','10');

USE db_car;
INSERT INTO cars (id,brand,model,category,pickup_city,price_per_day,currency,available) VALUES ('c0000000-0000-0000-0000-000000000001','Peugeot','208','economy','Paris','35','EUR',b'1');
INSERT INTO cars (id,brand,model,category,pickup_city,price_per_day,currency,available) VALUES ('c0000000-0000-0000-0000-000000000002','Renault','Clio','economy','Istanbul','30','EUR',b'1');
INSERT INTO cars (id,brand,model,category,pickup_city,price_per_day,currency,available) VALUES ('c0000000-0000-0000-0000-000000000003','Fiat','500','economy','Rome','40','EUR',b'1');
