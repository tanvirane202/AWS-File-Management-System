# AWS File Management System

## About the Project

I developed this project using Java and Spring Boot to manage files securely. Users can register, log in, upload files, download files and share files with other users.

JWT authentication is used to protect APIs. Amazon S3 is used for file storage, MySQL is used for database management, and AWS services are used for deployment and monitoring.

## Technologies Used

- Java 21
- Spring Boot
- Spring Security
- JWT Authentication
- Spring Data JPA
- MySQL 8.4
- Maven
- Postman
- AWS EC2
- AWS RDS
- Amazon S3
- IAM
- CloudWatch
- SNS

## Features

- User registration and login
- JWT-based authentication
- Secure REST APIs
- File upload and download
- File details and listing
- File sharing with other users
- READ permission for shared files
- Revoke file access
- Amazon S3 integration
- MySQL database integration

## Spring Boot Architecture

The project follows a layered architecture in Spring Boot.

```text
Client (Postman)
      |
      v
Spring Boot Application
      |
      v
Spring Security + JWT Authentication
      |
      v
Controller Layer
      |
      v
Service Layer
      |
      v
Repository Layer
      |
      v
MySQL Database (Amazon RDS)
```

### File Storage Flow

```text
Client
  |
  v
File Controller
  |
  v
File Service
  |
  v
Amazon S3 Bucket
```

### Main Components

- Controller: Handles REST API requests.
- Service: Contains application business logic.
- Repository: Handles database operations using Spring Data JPA.
- Entity: Represents database tables.
- Security: Handles JWT authentication and API access protection.
- MySQL: Stores user and file-related information.
- Amazon S3: Stores uploaded files.

## AWS Deployment

The application was deployed on an AWS EC2 instance.

AWS services used:

- **EC2:** Runs the Spring Boot application.
- **RDS:** Stores application data in MySQL.
- **S3:** Stores uploaded files.
- **IAM Role:** Allows EC2 to access S3 securely.
- **CloudWatch:** Monitors application logs.
- **Metric Filter:** Tracks application ERROR logs.
- **CloudWatch Alarm:** Generates alerts when application errors occur.
- **SNS:** Sends email notifications for alerts.

The Spring Boot application runs as a systemd service on EC2.

## API Endpoints

### Authentication

| Method | Endpoint |
|---|---|
| POST | /api/auth/register |
| POST | /api/auth/login |

### File Management

| Method | Endpoint |
|---|---|
| POST | /api/files/upload |
| GET | /api/files |
| GET | /api/files/{id} |
| GET | /api/files/{id}/download |
| DELETE | /api/files/{id} |

### File Sharing

| Method | Endpoint |
|---|---|
| POST | /api/files/{fileId}/share |
| DELETE | /api/files/{fileId}/revoke/{userId} |

### S3 Operations

| Method | Endpoint |
|---|---|
| POST | /api/s3/upload |
| GET | /api/s3/download?key={key} |
| DELETE | /api/s3/delete?key={key} |

## Postman Testing

I tested the deployed application using Postman.

The following operations were successfully tested:

1. User login and JWT token generation.
2. File upload.
3. Sharing a file with another user using READ permission.
4. Revoking file access.

For protected APIs, the JWT token is passed in the Authorization header:

```text
Authorization: Bearer <JWT_TOKEN>
```

Base URL:

```text
http://<EC2_PUBLIC_IP>:9091
```

## Run Locally

### Requirements

- Java 21
- MySQL 8.4
- Maven
- AWS Account
- Amazon S3 Bucket

### 1. Create Database

```sql
CREATE DATABASE tanvidb;
```

### 2. Configure Application

Update your database credentials and AWS configuration in `application.properties`.

Use your own MySQL database credentials and AWS S3 configuration.

Do not upload passwords, JWT secrets or AWS credentials to GitHub.

### 3. Build the Project

In Eclipse, use:

Run As → Maven build

Goals:

```text
clean package -DskipTests
```

### 4. Run the Application

Run the generated JAR file:

```bash
java -jar filesystem-0.0.1-SNAPSHOT.jar
```

The application runs on port 9091.

## Author

Tanvi Sanjay Rane

B.E. Computer Science and Engineering
