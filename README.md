Mutual Fund Portfolio Manager

PROJECT OVERVIEW

The Mutual Fund Portfolio Manager is a Java-based desktop application developed using Java Swing and MySQL. It helps users manage their mutual fund portfolios, monitor portfolio performance, track transactions, and plan investments through Systematic Investment Plans (SIPs).

The application provides separate interfaces for Admin and User roles, with database connectivity implemented using JDBC.

FEATURES

User Features
- User registration and login authentication.
- View available mutual funds.
- Buy and sell mutual fund units.
- View transaction history.
- Track mutual fund portfolio performance.
- Add and manage external mutual fund holdings.
- Compare multiple mutual funds.
- Perform risk assessment.
- Calculate SIP investments.
- Set and track investment goals.
- Manage user profile.
Admin Features
- Admin login.
- Add and manage mutual funds.
- Update mutual fund NAV.
- Manage SIP names.
- View and remove users.
- View reports.
- Manage profile.
TECHNOLOGIES USED
- Programming Language: Java
- GUI: Java Swing and AWT
- Database: MySQL
- Database Connectivity: JDBC
- IDE: IntelliJ IDEA / Eclipse / NetBeans
- Database Tool: MySQL Workbench
SYSTEM REQUIREMENTS
- Java JDK 17 or later
- MySQL Server 8.0 or later
- MySQL Connector/J
- Java-compatible IDE or Command Prompt
DATABASE CONFIGURATION
1. Install and start MySQL Server.
2. Create a database named miniproj.
3. Create the required tables using the SQL script provided in the repository.
4. Add MySQL Connector/J to the Java project's classpath.
5. Set the DB_USER and DB_PASSWORD environment variables with your MySQL credentials.
6. Ensure that the JDBC connection URL points to your local MySQL database.
Note: Database credentials are not included in this repository. Users must configure their own credentials before running the application.

HOW TO RUN
1. Clone or download this repository.
2. Open the project in your preferred Java IDE.
3. Configure the MySQL database.
4. Add the MySQL Connector/J library.
5. Update the database connection settings.
6. Compile and run MutualFundManager.java.
7. Log in using an existing account or register a new user.
APPLICATION MODULES
- Authentication Module
- Mutual Fund Management Module
- Buy and Sell Module
- SIP Management Module
- Portfolio Management Module
- Fund Comparison Module
- Risk Assessment Module
- Investment Goal Module
- Transaction Management Module
- Admin Management Module
FUTURE ENHANCEMENTS
- Integration with live mutual fund NAV data.
- Interactive portfolio performance charts.
- Enhanced investment analytics.
- Automated SIP reminders.
- Improved security and authentication.
AUTHOR

Developed as an academic Java and Database Management project.

LICENSE

This project is intended for educational and academic purposes.
