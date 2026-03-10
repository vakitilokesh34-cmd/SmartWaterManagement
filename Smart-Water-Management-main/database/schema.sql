-- Smart Building Water Usage Monitoring and Billing System
-- Schema Creation Script (SQL Server / Std SQL compatible)

-- =============================================
-- Drop Tables if they exist (Order matters due to FKs)
-- =============================================
/*
DROP TABLE IF EXISTS Alerts;
DROP TABLE IF EXISTS Billing;
DROP TABLE IF EXISTS Consumption_Log;
DROP TABLE IF EXISTS Water_Meter;
DROP TABLE IF EXISTS Users;
DROP TABLE IF EXISTS Roles;
*/

-- =============================================
-- 1. Create Tables
-- =============================================

-- Create Roles Table
CREATE TABLE Roles (
    RoleID INT PRIMARY KEY IDENTITY(1,1),
    RoleName VARCHAR(50) NOT NULL UNIQUE,
    Description VARCHAR(255)
);

-- Create Users Table
CREATE TABLE Users (
    UserID INT PRIMARY KEY IDENTITY(1,1),
    Username VARCHAR(50) NOT NULL,
    Email VARCHAR(100) NOT NULL UNIQUE,
    PasswordHash VARCHAR(255) NOT NULL,
    RoleID INT NOT NULL,
    CreatedAt DATETIME DEFAULT GETDATE(),
    FOREIGN KEY (RoleID) REFERENCES Roles(RoleID)
);

-- Create Water_Meter Table
CREATE TABLE Water_Meter (
    MeterID INT PRIMARY KEY IDENTITY(1,1),
    UserID INT, 
    SerialNumber VARCHAR(50) NOT NULL UNIQUE, 
    Location VARCHAR(100),
    InstallDate DATE DEFAULT GETDATE(),
    Status VARCHAR(20) CHECK (Status IN ('Active', 'Inactive', 'Maintenance')) DEFAULT 'Active',
    FOREIGN KEY (UserID) REFERENCES Users(UserID)
);

-- Create Consumption_Log Table
CREATE TABLE Consumption_Log (
    LogID BIGINT PRIMARY KEY IDENTITY(1,1),
    MeterID INT NOT NULL,
    Timestamp DATETIME DEFAULT GETDATE(),
    -- ReadingValue: The cumulative reading on the meter
    ReadingValue DECIMAL(10, 2) NOT NULL, 
    -- ConsumptionAmount: The delta from the previous reading
    ConsumptionAmount DECIMAL(10, 2) NOT NULL CHECK (ConsumptionAmount >= 0),
    FOREIGN KEY (MeterID) REFERENCES Water_Meter(MeterID)
);

-- Create Billing Table
CREATE TABLE Billing (
    BillID INT PRIMARY KEY IDENTITY(1,1),
    UserID INT NOT NULL,
    MeterID INT NOT NULL,
    PeriodStart DATE NOT NULL,
    PeriodEnd DATE NOT NULL,
    TotalConsumption DECIMAL(10, 2) NOT NULL CHECK (TotalConsumption >= 0),
    RatePerUnit DECIMAL(10, 2) NOT NULL,
    AmountDue DECIMAL(10, 2) NOT NULL CHECK (AmountDue >= 0),
    PaymentStatus VARCHAR(20) CHECK (PaymentStatus IN ('Pending', 'Paid', 'Overdue')) DEFAULT 'Pending',
    GeneratedAt DATETIME DEFAULT GETDATE(),
    FOREIGN KEY (UserID) REFERENCES Users(UserID),
    FOREIGN KEY (MeterID) REFERENCES Water_Meter(MeterID),
    CONSTRAINT CHK_Dates CHECK (PeriodEnd >= PeriodStart)
);

-- Create Alerts Table
CREATE TABLE Alerts (
    AlertID INT PRIMARY KEY IDENTITY(1,1),
    MeterID INT NOT NULL,
    AlertType VARCHAR(50) CHECK (AlertType IN ('Leak', 'Tamper', 'HighUsage', 'Disconnect')),
    Message VARCHAR(255),
    Timestamp DATETIME DEFAULT GETDATE(),
    Status VARCHAR(20) CHECK (Status IN ('New', 'Acknowledged', 'Resolved')) DEFAULT 'New',
    FOREIGN KEY (MeterID) REFERENCES Water_Meter(MeterID)
);

-- =============================================
-- 2. Insert Sample Data
-- =============================================

-- Insert Roles
INSERT INTO Roles (RoleName, Description) VALUES 
('Admin', 'System Administrator'),
('Resident', 'Apartment Tenant'),
('Maintenance', 'Maintenance Staff');

-- Insert Users
INSERT INTO Users (Username, Email, PasswordHash, RoleID) VALUES 
('admin_user', 'admin@smartbuilding.com', 'hashed_secret', 1),
('john_doe', 'john.doe@email.com', 'hashed_pass_1', 2),
('jane_smith', 'jane.smith@email.com', 'hashed_pass_2', 2),
('tech_guy', 'tech@smartbuilding.com', 'hashed_pass_3', 3);

-- Insert Water Meters
INSERT INTO Water_Meter (UserID, SerialNumber, Location, Status) VALUES 
(2, 'WM-101-A', 'Apt 101 Kitchen', 'Active'),
(3, 'WM-102-A', 'Apt 102 Kitchen', 'Active'),
(NULL, 'WM-MAIN-01', 'Building Main Intake', 'Active');

-- Insert Consumption Logs
-- Simulating some readings for Meter 1 (John Doe)
INSERT INTO Consumption_Log (MeterID, Timestamp, ReadingValue, ConsumptionAmount) VALUES 
(1, DATEADD(HOUR, -24, GETDATE()), 100.00, 0.00),
(1, DATEADD(HOUR, -23, GETDATE()), 100.50, 0.50),
(1, DATEADD(HOUR, -22, GETDATE()), 101.20, 0.70),
(1, DATEADD(HOUR, -1, GETDATE()), 105.00, 3.80); -- catch up

-- Insert Billing
INSERT INTO Billing (UserID, MeterID, PeriodStart, PeriodEnd, TotalConsumption, RatePerUnit, AmountDue, PaymentStatus) VALUES 
(2, 1, '2023-10-01', '2023-10-31', 15.00, 2.50, 37.50, 'Pending'),
(3, 2, '2023-10-01', '2023-10-31', 12.00, 2.50, 30.00, 'Paid');

-- Insert Alerts
INSERT INTO Alerts (MeterID, AlertType, Message, Status) VALUES 
(1, 'HighUsage', 'Unusual consumption spike detected.', 'New'),
(3, 'Leak', 'Continuous low flow detected at main intake.', 'Acknowledged');
