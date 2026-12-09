## Backend Structure

src/main/java/com/icanon/backend

```
├── auth
│   └── dto
│   │   ├── LoginRequest.java
│   │   ├── LoginResponse.java
│   │   ├── SignupRequest.java
│   │   └── SignupResponse.java
│   ├── controller
│   │   └──AuthController.java
│   └── service
│       ├── AuthService.java
│       └── AuthServiceImpl.java
│
├── config
│   ├── jwt
│   │   ├── JwtAuthFilter.java
│   │   ├── JwtConfig.java
│   │   └── JwtService.java
│   ├── AppConfig.java
│   ├── AsyncConfig.java
│   └── SecurityConfig.java
│
├── billing
│   ├── controller
│   │   └── BillingController.java
│   ├── dto
│   │   ├── BillingDto.java
│   │   └── InvoiceDto.java
│   ├── service
│   │   ├── BillingService.java
│   │   └── BillingServiceImpl.java
│   ├── repository
│   │   └── BillingRepository.java
│   ├── entity
│   │   ├── Billing.java
│   │   ├── PaymentStatus.java
│   │   └── PaymentMethods.java
│   └── mapper
│       └── BillingMapper.java
│
├── common
│   └── exception
│       ├── GlobalExceptionHandler.java
│       └── ApiException.java
│
├── customer
│   ├── controller
│   │   └── CustomerController.java
│   ├── service
│   │   ├── CustomerService.java
│   │   └── CustomerServiceImpl.java
│   ├── repository
│   │   └── CustomerRepository.java
│   ├── entity
│   │   ├── Customer.java
│   │   └── Role.java
│   └── mapper
│       └── CustomerMapper.java
│
├── customer_subscription
│   ├── dto
│   │   └── CustomerSubscriptionDto.java
│   ├── repository
│   │   └── CustomerSubscriptionRepository.java
│   ├── entity
│   │   ├── CustomerSubscription.java
│   │   └── SubscriptionStatus.java
│   └── mapper
│       └── CustomerSubscriptionMapper.java
│
├── image
│   ├── controller
│   │   └── ImageController.java
│   ├── dto
│   │   └── ImageDto.java
│   ├── entity
│   │   └── Image.java
│   ├── repository
│   │   └── ImageRepository.java
│   ├── service
│   │   ├── ImageService.java
│   │   └── ImageServiceImpl.java
│   └── mapper
│       └── ImageMapper.java
│
├── processing_batch
│   ├── controller
│   │   └── ProcessingBatchController.java
│   ├── dto
│   │   └── BatchDto.java
│   ├── service
│   │   ├── ProcessingBatchService.java
│   │   └── ProcessingBatchServiceImpl.java
│   ├── repository
│   │   └── ProcessingBatchRepository.java
│   ├── entity
│   │   └── ProcessingBatch.java
│   └── mapper
│       └── ProcessingBatchMapper.java
│
├── subscription_plan
│   ├── controller
│   │   └── SubscriptionPlanController.java
│   ├── dto
│   │   └── SubscriptionPlanDto.java
│   ├── service
│   │   ├── SubscriptionPlanService.java
│   │   └── SubscriptionPlanServiceImpl.java
│   ├── repository
│   │   └── SubscriptionPlanRepository.java
│   ├── entity
│   │   ├── SubscriptionPlan.java
│   │   └── BillingInterval.java
│   └── mapper
│       └── SubscriptionPlanMapper.java
```

## End Points
## AuthController
| Method |       Endpoint       |   Auth   | Request Body                                                  | Response                                                 |
| :----: | :------------------: | :------: | :------------------------------------------------------------ | :------------------------------------------------------- |
|  POST  | `/api/auth/register` |  Public  | `SignUpRequest { name, surname, email, cellphone, password }` | `LoginResponse { token, user:{ name, surname, email } }` |
|  POST  |   `/api/auth/login`  |  Public  | `LoginRequest { email, password }`                            | `LoginResponse`                                          |
|  POST  |  `/api/auth/logout`  | Required | `{}`                                                          | `200 OK`                                                 |
|   GET  |    `/api/auth/me`    | Required | `{}`                                                          | `Me { name, surname, email, cellphone }`                 |


## CustomerController
| Method |       Endpoint      |   Auth   | Request Body                          | Response                                                  |
| :----: | :-----------------: | :------: | :------------------------------------ | :-------------------------------------------------------- |
|   GET  | `/api/customers/me` | Required | `{}`                                  | `CustomerDto { name, surname, email, cellphone, status }` |
|   PUT  | `/api/customers/me` | Required | `{ name, surname, email, cellphone }` | `CustomerDto`                                             |

## SubscriptionPlanController
| Method |            Endpoint           |   Auth   | Request Body | Response                                                                                               |
| :----: | :---------------------------: | :------: | :----------- | :----------------------------------------------------------------------------------------------------- |
|   GET  |   `/api/subscriptions/plans`  |  Public  | `{}`         | `[ SubscriptionPlanDto { subscription_id, name, description, billing_interval, price, features[] } ]`                      |
|   GET  |    `/api/subscriptions/me`    | Required | `{}`         | `CustomerSubscriptionDto { customer_subscription_id, plan_id, status, billing_day, start_date, next_billing_date, plan_name }` |
|  POST  | `/api/subscriptions/checkout` | Required | `{ planId }` | `{ url: "https://checkout.stripe.com/..." }` |
|  POST  |  `/api/subscriptions/cancel`  | Required | `{}`         | `200 OK`  |
|  POST  |   `/api/subscriptions/pause`  | Required | `{}`         | `200 OK`  |
|  POST  |  `/api/subscriptions/resume`  | Required | `{}`         | `200 OK`  |

## BillingController
| Method |       Endpoint      |   Auth   | Query Params | Response                                                                                                         |
| :----: | :-----------------: | :------: | :----------- | :--------------------------------------------------------------------------------------------------------------- |
|   GET  |    `/api/billing`   | Required | `page, size` | `[ BillingDto { billing_id, amount, currency, status, payment_method, paid_at, created_at, stripe_invoice_id } ]`           |
|   GET  | `/api/billing/{id}` | Required | `{}`         | `InvoiceDto { billing_id, customer_subscription_id, amount, currency, status, payment_method, paid_at, stripe_invoice_id }` |

## ProcessingBatchController
| Method |             Endpoint            |   Auth   | Request Body                     | Response                                                                                       |
| :----: | :-----------------------------: | :------: | :------------------------------- | :--------------------------------------------------------------------------------------------- |
|  POST  |      `/api/batches/upload`      | Required | `multipart/form-data (images[])` | `BatchDto{ batch_id, status: "PENDING", uploaded_at }`                                                 |
|   GET  |          `/api/batches`         | Required | `{}`                             | `[ BatchDto { batch_id, customer_id, status, uploaded_at } ]`                                           |
|   GET  |     `/api/batches/{batchId}`    | Required | `{}`                             | `BatchDto { batch_id, customer_id, status, uploaded_at }`                                               |
|   GET  | `/api/batches/{batchId}/images` | Required | `sortBy, order`                  | `[ ImageDto { image_id, url, score, sharpness_score, brightness_score, contrast_score, noise_score } ]` |
|  POST  | `/api/batches/{batchId}/export` | Required | `{ threshold }`                  | `ZIP file`                                                                                     |
| DELETE |     `/api/batches/{batchId}`    | Required | `{}`                             | `200 OK`                                                                                       |

## ImageController
| Method |         Endpoint        |   Auth   | Request Body | Response                                                                                                              |
| :----: | :---------------------: | :------: | :----------- | :-------------------------------------------------------------------------------------------------------------------- |
|   GET  | `/api/images/{imageId}` | Required | `{}`         | `ImageDto { image_id, batch_id, file_path, url, sharpness_score, brightness_score, contrast_score, noise_score, final_score }` |

