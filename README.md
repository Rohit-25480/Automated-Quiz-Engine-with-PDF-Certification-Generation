# Automated Quiz Engine with PDF Certification Generation

A comprehensive web-based quiz application built with Java Servlets, MySQL, and modern web technologies that provides automated quizzes with PDF certificate generation for successful participants.

## Features

- **User Authentication**: Simple login system with name and email
- **Dynamic Quiz Generation**: Random questions fetched from MySQL database
- **Real-time Quiz Interface**: Interactive quiz with timer and navigation
- **Score Calculation**: Automatic scoring and percentage calculation
- **PDF Certificate Generation**: Professional certificates for users scoring >70%
- **Responsive Design**: Mobile-friendly interface using modern CSS
- **Session Management**: Secure user sessions with timeout

## Technical Stack

### Backend
- **Java**: JDK 25
- **Servlet Container**: Apache Tomcat 9.0
- **Database**: MySQL 8.0
- **PDF Library**: OpenPDF (iText compatible)
- **JSON Processing**: Google Gson

### Frontend
- **HTML5**: Semantic markup
- **CSS3**: Responsive design with modern styling
- **JavaScript ES6**: Fetch API for dynamic interactions
- **Typography**: Google Fonts (Segoe UI)

## Project Structure

```
src/
├── main/
│   ├── java/
│   │   └── com/
│   │       └── quiz/
│   │           ├── servlet/
│   │           │   ├── LoginServlet.java
│   │           │   ├── QuizServlet.java
│   │           │   └── CertificateServlet.java
│   │           └── util/
│   │               └── DBConnection.java
│   └── webapp/
│       ├── WEB-INF/
│       │   ├── lib/
│       │   └── web.xml
│       ├── index.html
│       ├── styles.css
│       ├── script.js
│       ├── error404.html
│       └── error500.html
└── database_setup.sql
```

## Database Schema

### Tables

#### users
- `id` (INT, PRIMARY KEY, AUTO_INCREMENT)
- `name` (VARCHAR(100), NOT NULL)
- `email` (VARCHAR(100), UNIQUE, NOT NULL)
- `created_at` (TIMESTAMP, DEFAULT CURRENT_TIMESTAMP)

#### questions
- `id` (INT, PRIMARY KEY, AUTO_INCREMENT)
- `text` (TEXT, NOT NULL)
- `optionA` (VARCHAR(255), NOT NULL)
- `optionB` (VARCHAR(255), NOT NULL)
- `optionC` (VARCHAR(255), NOT NULL)
- `optionD` (VARCHAR(255), NOT NULL)
- `correct_ans` (CHAR(1), CHECK IN ('A', 'B', 'C', 'D'))
- `created_at` (TIMESTAMP, DEFAULT CURRENT_TIMESTAMP)

#### scores
- `id` (INT, PRIMARY KEY, AUTO_INCREMENT)
- `user_id` (INT, FOREIGN KEY references users.id)
- `score` (INT, NOT NULL)
- `total_questions` (INT, NOT NULL)
- `percentage` (DECIMAL(5,2), NOT NULL)
- `quiz_date` (TIMESTAMP, DEFAULT CURRENT_TIMESTAMP)

## Setup Instructions

### Prerequisites
- JDK 25 or higher
- Apache Tomcat 9.0
- MySQL 8.0
- Eclipse IDE (for Dynamic Web Project development)

### Database Setup

1. Start MySQL server
2. Execute the database setup script:
   ```sql
   mysql -u root -p < database_setup.sql
   ```

### Project Setup in Eclipse

1. Create a new Dynamic Web Project
2. Set target runtime to Apache Tomcat 9.0
3. Configure project structure as shown above
4. Add required dependencies to `WEB-INF/lib`:
   - `mysql-connector-java-8.0.xx.jar`
   - `gson-2.8.x.jar`
   - `openpdf-1.3.x.jar`

### Deployment

1. Export the project as a WAR file
2. Deploy to Tomcat's `webapps` directory
3. Start Tomcat server
4. Access the application at `http://localhost:8080/quiz-engine/`

## API Endpoints

### POST /login
Authenticates or registers a user
- Parameters: `name`, `email`
- Response: JSON with user information and session data

### GET /quiz
Fetches random questions
- Parameters: `count` (optional, default: 10)
- Response: JSON array of questions

### POST /quiz
Submits quiz answers
- Parameters: `userId`, `answers`, individual answer fields
- Response: JSON with quiz results

### GET /certificate
Generates PDF certificate
- Parameters: `userId`, `scoreId`
- Response: PDF file download

## Configuration

### Database Connection
Update `DBConnection.java` with your MySQL credentials:
```java
private static final String URL = "jdbc:mysql://localhost:3306/quiz_db";
private static final String USER = "root";
private static final String PASSWORD = "root";
```

### Quiz Settings
Modify in `web.xml`:
- `quiz.passing.percentage`: Minimum score for certificate (default: 70)
- `quiz.default.question.count`: Default number of questions (default: 10)

## Features in Detail

### User Authentication
- Simple form-based authentication
- Automatic user registration for new emails
- Session management with 30-minute timeout

### Quiz System
- Random question selection using `ORDER BY RAND()`
- Question navigation with Previous/Next buttons
- Real-time answer validation
- Timer functionality
- Progress tracking

### Certificate Generation
- Professional PDF layout using OpenPDF
- Includes user name, score, percentage, and completion date
- Only available for users scoring 70% or higher
- Automatic download functionality

### Responsive Design
- Mobile-first approach
- Fluid layouts using CSS Grid and Flexbox
- Touch-friendly interface elements
- Optimized for various screen sizes

## Security Considerations

- SQL injection prevention using PreparedStatement
- Session management with secure cookies
- Input validation on both client and server side
- Character encoding filter for UTF-8 support
- Error handling with custom error pages

## Troubleshooting

### Common Issues

1. **Database Connection Error**
   - Verify MySQL server is running
   - Check connection parameters in DBConnection.java
   - Ensure MySQL connector JAR is in WEB-INF/lib

2. **PDF Generation Error**
   - Verify OpenPDF JAR is in WEB-INF/lib
   - Check user has passed the quiz (score >= 70%)

3. **JavaScript Errors**
   - Check browser console for errors
   - Verify all static files are accessible
   - Ensure servlet mappings are correct in web.xml

## Future Enhancements

- Admin panel for question management
- Multiple quiz categories
- User dashboard with quiz history
- Email notifications for certificates
- Advanced analytics and reporting
- Integration with learning management systems

## License

This project is provided as-is for educational and development purposes.

## Support

For technical support or questions, please refer to the troubleshooting section or contact the development team.
