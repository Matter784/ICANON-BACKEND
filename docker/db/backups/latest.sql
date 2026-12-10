-- MySQL dump 10.13  Distrib 8.0.34, for Linux (x86_64)
--
-- Host: localhost    Database: icanon
-- ------------------------------------------------------
-- Server version	8.0.34

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `icanon`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `icanon` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `icanon`;

--
-- Table structure for table `billing`
--

DROP TABLE IF EXISTS `billing`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `billing` (
  `billing_id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(255) NOT NULL,
  `due_date` datetime(6) DEFAULT NULL,
  `paid_at` datetime(6) DEFAULT NULL,
  `status` enum('DRAFT','OPEN','PAID','PAST_DUE','UNCOLLECTIBLE','VOID') NOT NULL,
  `stripe_invoice_id` varchar(255) DEFAULT NULL,
  `customer_id` binary(16) NOT NULL,
  `customer_subscription_id` binary(16) NOT NULL,
  `payment_method` enum('BANK_TRANSFER','CARD','DIGITAL_WALLET','LINK','PAYPAL') DEFAULT NULL,
  PRIMARY KEY (`billing_id`),
  UNIQUE KEY `UKqm2j92722bv3k99qgch05ibtn` (`stripe_invoice_id`),
  KEY `idx_customer_subscription_id` (`customer_subscription_id`),
  KEY `idx_stripe_invoice_id` (`stripe_invoice_id`),
  KEY `FKi5qvxwasprlng6q0il95rxuw9` (`customer_id`),
  CONSTRAINT `FKi5qvxwasprlng6q0il95rxuw9` FOREIGN KEY (`customer_id`) REFERENCES `customer` (`customer_id`),
  CONSTRAINT `FKtjgj8uat2xrihii9p3ex453nj` FOREIGN KEY (`customer_subscription_id`) REFERENCES `customer_subscription` (`customer_subscription_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `billing`
--

LOCK TABLES `billing` WRITE;
/*!40000 ALTER TABLE `billing` DISABLE KEYS */;
/*!40000 ALTER TABLE `billing` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer`
--

DROP TABLE IF EXISTS `customer`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `customer` (
  `customer_id` binary(16) NOT NULL,
  `cellphone` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `email` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `role` enum('ADMIN','CUSTOMER') NOT NULL,
  `stripe_customer_id` varchar(255) DEFAULT NULL,
  `surname` varchar(255) NOT NULL,
  PRIMARY KEY (`customer_id`),
  UNIQUE KEY `UKdwk6cx0afu8bs9o4t536v1j5v` (`email`),
  UNIQUE KEY `UK5l6eb0gwfik2682utsuowgc78` (`stripe_customer_id`),
  KEY `idx_customer_email` (`email`),
  KEY `idx_stripe_customer_id` (`stripe_customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer`
--

LOCK TABLES `customer` WRITE;
/*!40000 ALTER TABLE `customer` DISABLE KEYS */;
INSERT INTO `customer` VALUES (_binary 'I‚œj©·a	Áº\ß3','0821234567','2026-04-30 12:38:20.214540','user@example.com','string','$2a$10$p8WNzduMjZhqVvaWunUj3eQ275pkA64b4d.xHXN9f3uETnbk8r3J.','CUSTOMER',NULL,'string'),(_binary 'I%hú·a	Áº\ß3','0660223787','2026-04-30 12:38:36.524938','tshidishomaditsi1234@gmail.com','Matter','$2a$10$ZfzyQIfe/mXdXgxNU9eM8eEsYzo/nTUl7/Erh2hAje8zhRxSwDSmC','CUSTOMER',NULL,'Maditsi'),(_binary '[¼˜XdM·a	Áº\ß3','0660223787','2026-05-02 00:13:46.743705','tshidishomaditsi1@gmail.com','Matter','$2a$10$PO6ebk1LqUxvAXc2EAkzI.j0BpN0aC2E4cESpgc.0uyO6wG1pAXQ6','CUSTOMER',NULL,'Maditsi'),(_binary '*p»\ò›J¼¤b‹ø\0­<´','0660223787','2026-12-07 09:23:59.332560','tshidishomaditsi@gmail.com','Tshidisho','$2a$10$Z47I4v5YtIg3lsrKak4K2e9cZ2sdQTxpgWmqRWNdswSsPy1uNwuWi','CUSTOMER',NULL,'Maditsi');
/*!40000 ALTER TABLE `customer` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer_subscription`
--

DROP TABLE IF EXISTS `customer_subscription`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `customer_subscription` (
  `customer_subscription_id` binary(16) NOT NULL,
  `next_billing_date` datetime(6) DEFAULT NULL,
  `start_date` datetime(6) NOT NULL,
  `stripe_subscription_id` varchar(255) DEFAULT NULL,
  `subscription_status` enum('ACTIVE','CANCELLED','PAST_DUE','PAUSED','TRIAL') NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `price_plan_id` bigint NOT NULL,
  PRIMARY KEY (`customer_subscription_id`),
  UNIQUE KEY `UKcgghfffnnqp91wf548ijyq79h` (`stripe_subscription_id`),
  KEY `idx_customer` (`customer_id`),
  KEY `idx_price_plan` (`price_plan_id`),
  KEY `idx_stripe_subscription` (`stripe_subscription_id`),
  CONSTRAINT `FKdvl2qras1ixk3pr0uuo5kc2y0` FOREIGN KEY (`customer_id`) REFERENCES `customer` (`customer_id`),
  CONSTRAINT `FKft7ymxo7i06whkb37kpiyqv3c` FOREIGN KEY (`price_plan_id`) REFERENCES `price_plan` (`price_plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer_subscription`
--

LOCK TABLES `customer_subscription` WRITE;
/*!40000 ALTER TABLE `customer_subscription` DISABLE KEYS */;
/*!40000 ALTER TABLE `customer_subscription` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `image`
--

DROP TABLE IF EXISTS `image`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `image` (
  `image_id` binary(16) NOT NULL,
  `brightness` decimal(5,4) DEFAULT NULL,
  `composition` decimal(5,4) DEFAULT NULL,
  `contrast_iqr` decimal(5,4) DEFAULT NULL,
  `contrast_midtones` decimal(5,4) DEFAULT NULL,
  `faces` int DEFAULT NULL,
  `file_path` varchar(255) DEFAULT NULL,
  `noise` decimal(5,4) DEFAULT NULL,
  `processed` bit(1) NOT NULL,
  `score` decimal(5,4) DEFAULT NULL,
  `sharpness` decimal(5,4) DEFAULT NULL,
  `batch_id` binary(16) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `original_file_name` varchar(255) NOT NULL,
  `mime_type` varchar(255) NOT NULL,
  `raw_file_path` varchar(255) NOT NULL,
  `uploaded` bit(1) NOT NULL,
  `upscaled` bit(1) NOT NULL,
  `upscaled_file_path` varchar(255) DEFAULT NULL,
  `upscaled_view_file_path` varchar(255) DEFAULT NULL,
  `view_file_path` varchar(255) NOT NULL,
  PRIMARY KEY (`image_id`),
  KEY `idx_customer` (`customer_id`),
  KEY `idx_batch` (`batch_id`),
  KEY `idx_score` (`score`),
  CONSTRAINT `FKq451vvn41y6ga2b87g0n83657` FOREIGN KEY (`batch_id`) REFERENCES `processing_batch` (`batch_id`),
  CONSTRAINT `FKtp2tfmvijj2iu31avtnwptxfv` FOREIGN KEY (`customer_id`) REFERENCES `customer` (`customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `image`
--

LOCK TABLES `image` WRITE;
/*!40000 ALTER TABLE `image` DISABLE KEYS */;
INSERT INTO `image` VALUES (_binary 'IDe·a	Áº\ß3',NULL,NULL,NULL,NULL,0,'1f144918-1e25-68fa-b761-09c117badf33/1f144919-16b6-65fb-b761-09c117badf33/1f144919-1f44-650c-b761-09c117badf33',NULL,_binary '\0',NULL,NULL,_binary 'I¶eû·a	Áº\ß3',_binary 'I%hú·a	Áº\ß3','','','',_binary '\0',_binary '\0',NULL,NULL,''),(_binary '[Â³…i¿·a	Áº\ß3',NULL,NULL,NULL,NULL,0,'1f145bbc-9858-644d-b761-09c117badf33/1f145bc2-a574-688e-b761-09c117badf33/1f145bc2-b385-69bf-b761-09c117badf33',NULL,_binary '\0',NULL,NULL,_binary '[Â¥thŽ·a	Áº\ß3',_binary '[¼˜XdM·a	Áº\ß3','','','',_binary '\0',_binary '\0',NULL,NULL,'');
/*!40000 ALTER TABLE `image` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `image_search`
--

DROP TABLE IF EXISTS `image_search`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `image_search` (
  `image_search_id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `message` varchar(255) NOT NULL,
  `status` enum('COMPLETED','FAILED','PENDING','PROCESSING') DEFAULT NULL,
  `customer_id` binary(16) NOT NULL,
  PRIMARY KEY (`image_search_id`),
  KEY `idx_customer` (`customer_id`),
  CONSTRAINT `FKaompo5ia4agpdlty0qyi1kl0p` FOREIGN KEY (`customer_id`) REFERENCES `customer` (`customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `image_search`
--

LOCK TABLES `image_search` WRITE;
/*!40000 ALTER TABLE `image_search` DISABLE KEYS */;
/*!40000 ALTER TABLE `image_search` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `image_search_result_images`
--

DROP TABLE IF EXISTS `image_search_result_images`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `image_search_result_images` (
  `image_search_id` bigint NOT NULL,
  `image_id` binary(16) DEFAULT NULL,
  KEY `FKnw2yaphca7chfw9tefkm04g6` (`image_search_id`),
  CONSTRAINT `FKnw2yaphca7chfw9tefkm04g6` FOREIGN KEY (`image_search_id`) REFERENCES `image_search` (`image_search_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `image_search_result_images`
--

LOCK TABLES `image_search_result_images` WRITE;
/*!40000 ALTER TABLE `image_search_result_images` DISABLE KEYS */;
/*!40000 ALTER TABLE `image_search_result_images` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `image_tag`
--

DROP TABLE IF EXISTS `image_tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `image_tag` (
  `confidence` double DEFAULT NULL,
  `image_id` binary(16) NOT NULL,
  `tag_id` bigint NOT NULL,
  PRIMARY KEY (`image_id`,`tag_id`),
  KEY `idx_tag_id` (`tag_id`),
  KEY `idx_image_id` (`image_id`),
  CONSTRAINT `FK28yowgjl7oksr7dc0wj7f5il` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`),
  CONSTRAINT `FKgb0metxaw60hmykntems06t5n` FOREIGN KEY (`image_id`) REFERENCES `image` (`image_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `image_tag`
--

LOCK TABLES `image_tag` WRITE;
/*!40000 ALTER TABLE `image_tag` DISABLE KEYS */;
/*!40000 ALTER TABLE `image_tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `payment`
--

DROP TABLE IF EXISTS `payment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment` (
  `payment_id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `card_brand` enum('MASTERCARD','VISA') DEFAULT NULL,
  `card_last_four` varchar(255) DEFAULT NULL,
  `currency` varchar(255) NOT NULL,
  `paid_at` datetime(6) DEFAULT NULL,
  `payment_method` enum('BANK_TRANSFER','CARD','DIGITAL_WALLET','PAYPAL') DEFAULT NULL,
  `status` enum('CANCELLED','FAILED','PENDING','SUCCESS') NOT NULL,
  `stripe_payment_intent_id` varchar(255) DEFAULT NULL,
  `billing_id` binary(16) NOT NULL,
  PRIMARY KEY (`payment_id`),
  UNIQUE KEY `UK9ggiq36o9fma45w3r5y8gekhb` (`stripe_payment_intent_id`),
  KEY `idx_billing` (`billing_id`),
  KEY `idx_stripe_payment_intent` (`stripe_payment_intent_id`),
  CONSTRAINT `FKe6nyre8vw8o0iimne80k9kqlr` FOREIGN KEY (`billing_id`) REFERENCES `billing` (`billing_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `payment`
--

LOCK TABLES `payment` WRITE;
/*!40000 ALTER TABLE `payment` DISABLE KEYS */;
/*!40000 ALTER TABLE `payment` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `price_plan`
--

DROP TABLE IF EXISTS `price_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `price_plan` (
  `price_plan_id` bigint NOT NULL AUTO_INCREMENT,
  `billing_interval` int NOT NULL,
  `description` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `price` decimal(7,2) NOT NULL,
  `stripe_price_id` varchar(255) NOT NULL,
  `subscription_plan_id` bigint NOT NULL,
  `tokens` bigint NOT NULL,
  PRIMARY KEY (`price_plan_id`),
  UNIQUE KEY `UK7qw9coog247otiq6tfpruh23h` (`stripe_price_id`),
  KEY `idx_subscription_plan` (`subscription_plan_id`),
  KEY `idx_stripe_price` (`stripe_price_id`),
  CONSTRAINT `FKhxvu1h0ldcoab886tu25ktsy9` FOREIGN KEY (`subscription_plan_id`) REFERENCES `subscription_plan` (`subscription_plan_id`),
  CONSTRAINT `price_plan_chk_1` CHECK ((`billing_interval` in (1,12)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `price_plan`
--

LOCK TABLES `price_plan` WRITE;
/*!40000 ALTER TABLE `price_plan` DISABLE KEYS */;
/*!40000 ALTER TABLE `price_plan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `processing_batch`
--

DROP TABLE IF EXISTS `processing_batch`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `processing_batch` (
  `batch_id` binary(16) NOT NULL,
  `failed_images` int NOT NULL,
  `processed_images` int NOT NULL,
  `status` enum('COMPLETED','FAILED','PENDING','PROCESSING') NOT NULL,
  `total_images` int NOT NULL,
  `uploaded_at` datetime(6) NOT NULL,
  `customer_id` binary(16) NOT NULL,
  PRIMARY KEY (`batch_id`),
  KEY `idx_customer` (`customer_id`),
  CONSTRAINT `FKqiibtb8xg5eqksnkefqhry15a` FOREIGN KEY (`customer_id`) REFERENCES `customer` (`customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `processing_batch`
--

LOCK TABLES `processing_batch` WRITE;
/*!40000 ALTER TABLE `processing_batch` DISABLE KEYS */;
INSERT INTO `processing_batch` VALUES (_binary 'I¶eû·a	Áº\ß3',0,0,'PENDING',1,'2026-04-30 12:39:02.588897',_binary 'I%hú·a	Áº\ß3'),(_binary '[Â¥thŽ·a	Áº\ß3',0,0,'PENDING',1,'2026-05-02 00:16:29.174980',_binary '[¼˜XdM·a	Áº\ß3');
/*!40000 ALTER TABLE `processing_batch` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `subscription_plan`
--

DROP TABLE IF EXISTS `subscription_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `subscription_plan` (
  `subscription_plan_id` bigint NOT NULL AUTO_INCREMENT,
  `description` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  PRIMARY KEY (`subscription_plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `subscription_plan`
--

LOCK TABLES `subscription_plan` WRITE;
/*!40000 ALTER TABLE `subscription_plan` DISABLE KEYS */;
/*!40000 ALTER TABLE `subscription_plan` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `tag`
--

DROP TABLE IF EXISTS `tag`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `tag` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(100) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK1wdpsed5kna2y38hnbgrnhi5b` (`name`),
  KEY `idx_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `tag`
--

LOCK TABLES `tag` WRITE;
/*!40000 ALTER TABLE `tag` DISABLE KEYS */;
/*!40000 ALTER TABLE `tag` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `token_transaction`
--

DROP TABLE IF EXISTS `token_transaction`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `token_transaction` (
  `id` bigint NOT NULL,
  `amount` bigint NOT NULL,
  `balance_after` bigint NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `reference_id` varchar(255) DEFAULT NULL,
  `reference_type` enum('AI_AGENT','IMAGE_PROCESS','IMAGE_UPSCALE','SUBSCRIPTION') NOT NULL,
  `transaction_type` enum('ADJUSTMENT_CREDIT','ADJUSTMENT_DEBIT','CREDIT','DEBIT','EXPIRED','REFUND') NOT NULL,
  `wallet_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_wallet_id_reference_type_reference_id_transaction_type` (`wallet_id`,`reference_type`,`reference_id`,`transaction_type`),
  KEY `idx_wallet_id` (`wallet_id`),
  CONSTRAINT `FK1np4944d47w5qk77odq7coglf` FOREIGN KEY (`wallet_id`) REFERENCES `token_wallet` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `token_transaction`
--

LOCK TABLES `token_transaction` WRITE;
/*!40000 ALTER TABLE `token_transaction` DISABLE KEYS */;
/*!40000 ALTER TABLE `token_transaction` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `token_transaction_seq`
--

DROP TABLE IF EXISTS `token_transaction_seq`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `token_transaction_seq` (
  `next_val` bigint DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `token_transaction_seq`
--

LOCK TABLES `token_transaction_seq` WRITE;
/*!40000 ALTER TABLE `token_transaction_seq` DISABLE KEYS */;
INSERT INTO `token_transaction_seq` VALUES (1);
/*!40000 ALTER TABLE `token_transaction_seq` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `token_wallet`
--

DROP TABLE IF EXISTS `token_wallet`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `token_wallet` (
  `id` binary(16) NOT NULL,
  `available_tokens` bigint NOT NULL,
  `customer_id` binary(16) NOT NULL,
  `expires_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `version` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKbfbd3xwywkn04bbohy0y5v2or` (`customer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `token_wallet`
--

LOCK TABLES `token_wallet` WRITE;
/*!40000 ALTER TABLE `token_wallet` DISABLE KEYS */;
/*!40000 ALTER TABLE `token_wallet` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-07 13:00:06
