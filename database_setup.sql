-- Automated Quiz Engine Database Setup
-- MySQL 8.0 compatible

-- Create database if not exists
CREATE DATABASE IF NOT EXISTS quiz_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Use the database
USE quiz_db;

-- Create users table
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create questions table
CREATE TABLE IF NOT EXISTS questions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    text TEXT NOT NULL,
    optionA VARCHAR(255) NOT NULL,
    optionB VARCHAR(255) NOT NULL,
    optionC VARCHAR(255) NOT NULL,
    optionD VARCHAR(255) NOT NULL,
    correct_ans CHAR(1) NOT NULL CHECK (correct_ans IN ('A', 'B', 'C', 'D')),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create scores table
CREATE TABLE IF NOT EXISTS scores (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    score INT NOT NULL,
    total_questions INT NOT NULL,
    percentage DECIMAL(5,2) NOT NULL,
    quiz_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Insert sample questions
INSERT INTO questions (text, optionA, optionB, optionC, optionD, correct_ans) VALUES
('What is the capital of France?', 'London', 'Berlin', 'Paris', 'Madrid', 'C'),
('Which programming language is used for Android development?', 'Swift', 'Kotlin', 'Python', 'JavaScript', 'B'),
('What does HTTP stand for?', 'HyperText Transfer Protocol', 'High Tech Transfer Protocol', 'Home Tool Transfer Protocol', 'HyperText Transaction Protocol', 'A'),
('Which database is a NoSQL database?', 'MySQL', 'PostgreSQL', 'MongoDB', 'Oracle', 'C'),
('What is the time complexity of binary search?', 'O(n)', 'O(log n)', 'O(n^2)', 'O(1)', 'B'),
('Which CSS property is used to change the text color?', 'text-color', 'color', 'font-color', 'text-style', 'B'),
('What is the latest version of Java?', 'Java 8', 'Java 11', 'Java 17', 'Java 25', 'D'),
('Which HTTP method is used to submit data to a server?', 'GET', 'POST', 'PUT', 'DELETE', 'B'),
('What is the purpose of the Git command "git clone"?', 'Create a new branch', 'Copy a repository', 'Merge branches', 'Delete a repository', 'B'),
('Which JavaScript method is used to select an element by ID?', 'getElementByClass()', 'getElementById()', 'querySelector()', 'selectElement()', 'B');

-- Insert sample users
INSERT INTO users (name, email) VALUES
('John Doe', 'john.doe@example.com'),
('Jane Smith', 'jane.smith@example.com'),
('Alice Johnson', 'alice.johnson@example.com');
