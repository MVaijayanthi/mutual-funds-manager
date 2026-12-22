MUTUAL FUND PORTFOLIO MANAGER

1. PROJECT INTRODUCTION

The Mutual Fund Portfolio Manager is a Java-based desktop application developed to help users manage and track their mutual fund investments.

The application provides features for managing funds, monitoring investments, calculating profits and losses, and tracking Systematic Investment Plans (SIPs).

It provides separate access for users and administrators.

2. TECHNOLOGIES USED

- Programming Language: Java
- GUI: Java Swing
- Database Connectivity: JDBC
- Database: MySQL

3. FEATURES

- User and Admin Login
- User Account Creation
- View Mutual Funds
- Add and Manage Mutual Funds
- Buy and Sell Mutual Funds
- SIP Management
- SIP Calculator
- Portfolio Tracking
- Profit and Loss Calculation
- Outside Investment Tracking
- Fund Comparison
- Risk Assessment
- Investment Goal Tracking
- NAV History Management
- Transaction History
- User Management

4. DATABASE DETAILS

The application uses MySQL to store and manage information.

The database stores:
- User details
- Mutual fund information
- Investment transactions
- SIP details
- Portfolio information
- Risk assessment details
- Investment goals
- NAV history

JDBC is used to connect the Java application with the MySQL database.

5. HOW TO RUN THE PROJECT

Requirements:
- Java JDK
- MySQL Server
- MySQL Connector/J
- Java IDE or Command Prompt

Steps:

1. Download or clone this repository.
2. Open the project in a Java IDE.
3. Start the MySQL server.
4. Create the required database.
5. Ensure the required database tables are created using the SQL statements in the Java program.
6. Configure the database username and password using environment variables:
   DB_USER
   DB_PASSWORD
7. Add MySQL Connector/J to the project classpath.
8. Compile and run MutualFundManager.java.

Note: The database name and connection URL must match the values configured in the Java source code.

6. SCREENSHOTS

Screenshots of the application can be added here to demonstrate its interface and features.

7. SECURITY

- Database credentials are read through environment variables.
- Do not upload passwords or sensitive information.
- Keep personal credentials outside the source code.

8. AUTHOR

M Vaijayanthi

GitHub: https://github.com/MVaijayanthi
