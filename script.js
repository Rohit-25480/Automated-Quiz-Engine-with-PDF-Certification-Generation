// ============================================================
// Global state
// ============================================================
let currentUser       = null;
let questions         = [];
let currentQuestionIndex = 0;
let userAnswers       = {};
let lastQuizResult    = null;
let timer             = null;
let startTime         = null;

// ============================================================
// DOM references
// ============================================================
const loginSection    = document.getElementById('loginSection');
const quizSection     = document.getElementById('quizSection');
const resultsSection  = document.getElementById('resultsSection');
const loginForm       = document.getElementById('loginForm');
const loginError      = document.getElementById('loginError');
const quizContainer   = document.getElementById('quizContainer');
const questionCounter = document.getElementById('questionCounter');
const timerDisplay    = document.getElementById('timer');
const prevBtn         = document.getElementById('prevBtn');
const nextBtn         = document.getElementById('nextBtn');
const submitBtn       = document.getElementById('submitBtn');
const resultsContainer= document.getElementById('resultsContainer');
const retakeBtn       = document.getElementById('retakeBtn');
const certificateBtn  = document.getElementById('certificateBtn');
const loadingOverlay  = document.getElementById('loadingOverlay');

// ============================================================
// Init
// ============================================================
document.addEventListener('DOMContentLoaded', function () {
    loginForm.addEventListener('submit', handleLogin);
    prevBtn.addEventListener('click', showPreviousQuestion);
    nextBtn.addEventListener('click', showNextQuestion);
    submitBtn.addEventListener('click', submitQuiz);
    retakeBtn.addEventListener('click', retakeQuiz);
    certificateBtn.addEventListener('click', downloadCertificate);
});

// ============================================================
// Login
// ============================================================
async function handleLogin(event) {
    event.preventDefault();

    const formData = new FormData(loginForm);
    const name  = formData.get('name').trim();
    const email = formData.get('email').trim();

    if (!name || !email) {
        showError('Please fill in all fields');
        return;
    }

    showLoading(true);

    try {
        const response = await fetch('/QuizEngine/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: `name=${encodeURIComponent(name)}&email=${encodeURIComponent(email)}`
        });

        const result = await response.json();

        if (result.success) {
            currentUser = { id: result.userId, name: result.userName, email: email };
            hideError();
            await loadQuestions();
            showQuizSection();
            startTimer();
        } else {
            showError(result.message || 'Login failed');
        }
    } catch (error) {
        console.error('Login error:', error);
        showError('Network error. Please try again.');
    } finally {
        showLoading(false);
    }
}

// ============================================================
// Load questions
// ============================================================
async function loadQuestions() {
    try {
        const response = await fetch('/QuizEngine/quiz?count=10');
        if (!response.ok) throw new Error('Failed to load questions');

        questions = await response.json();
        if (questions.length === 0) throw new Error('No questions available');

        questions.forEach((_, i) => { userAnswers[i] = null; });

        displayQuestion(0);
        updateNavigationButtons();
    } catch (error) {
        console.error('Load questions error:', error);
        showError('Failed to load questions. Please try again.');
    }
}

// ============================================================
// Display a question
// ============================================================
function displayQuestion(index) {
    if (index < 0 || index >= questions.length) return;

    currentQuestionIndex = index;
    const q = questions[index];

    const option = (letter) => `
        <label class="option-label ${userAnswers[index] === letter ? 'selected' : ''}">
            <input type="radio" name="question${index}" value="${letter}"
                   ${userAnswers[index] === letter ? 'checked' : ''}
                   onchange="selectAnswer(${index}, '${letter}')">
            <span class="option-text">${q['option' + letter]}</span>
        </label>`;

    quizContainer.innerHTML = `
        <div class="question-container">
            <div class="question-text">${index + 1}. ${q.text}</div>
            <div class="options-container">
                ${['A','B','C','D'].map(option).join('')}
            </div>
        </div>`;

    questionCounter.textContent = `Question ${index + 1} of ${questions.length}`;
    quizContainer.scrollTop = 0;
}

// ============================================================
// Answer selection
// ============================================================
function selectAnswer(questionIndex, answer) {
    userAnswers[questionIndex] = answer;

    document.querySelectorAll('.option-label').forEach(label => {
        label.classList.remove('selected');
        const radio = label.querySelector('input[type="radio"]');
        if (radio && radio.checked) label.classList.add('selected');
    });

    updateNavigationButtons();
}

function showPreviousQuestion() {
    if (currentQuestionIndex > 0) {
        displayQuestion(currentQuestionIndex - 1);
        updateNavigationButtons();
    }
}

function showNextQuestion() {
    if (currentQuestionIndex < questions.length - 1) {
        displayQuestion(currentQuestionIndex + 1);
        updateNavigationButtons();
    }
}

function updateNavigationButtons() {
    prevBtn.disabled = (currentQuestionIndex === 0);

    if (currentQuestionIndex === questions.length - 1) {
        nextBtn.classList.add('hidden');
        submitBtn.classList.remove('hidden');
    } else {
        nextBtn.classList.remove('hidden');
        submitBtn.classList.add('hidden');
    }

    const allAnswered = Object.values(userAnswers).every(a => a !== null);
    submitBtn.disabled = !allAnswered;
}

// ============================================================
// Submit quiz
// ============================================================
async function submitQuiz() {
    const allAnswered = Object.values(userAnswers).every(a => a !== null);
    if (!allAnswered) {
        showError('Please answer all questions before submitting');
        return;
    }

    if (!currentUser || !currentUser.id) {
        showError('Session expired. Please log in again.');
        return;
    }

    showLoading(true);
    stopTimer();

    try {
        const params = new URLSearchParams();
        params.append('userId',  currentUser.id);
        params.append('answers', JSON.stringify(questions.map(q => q.id)));

        Object.entries(userAnswers).forEach(([i, answer]) => {
            params.append('answer' + i, answer);
        });

        const response = await fetch('/QuizEngine/quiz', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
            body: params
        });

        if (!response.ok) {
            const errText = await response.text();
            throw new Error(`HTTP ${response.status}: ${errText}`);
        }

        const result = await response.json();
        console.log('Quiz result:', result);

        if (result.status === 'success' && result.scoreId) {
            const scoreIdNum = parseInt(result.scoreId);
            if (isNaN(scoreIdNum) || scoreIdNum <= 0) {
                showError('Invalid score ID from server. Please try again.');
                return;
            }

            displayResults({
                correctAnswers: result.correctAnswers  || 0,
                totalQuestions: result.totalQuestions  || 10,
                percentage:     result.percentage      || 0,
                passed:         result.percentage      >= 70,
                scoreId:        scoreIdNum
            });
        } else {
            showError(result.message || 'Quiz submission failed. Please try again.');
        }

    } catch (error) {
        console.error('Submit quiz error:', error);
        showError('Failed to submit quiz. Please try again.');
    } finally {
        showLoading(false);
    }
}

// ============================================================
// Display results
// ============================================================
function displayResults(result) {
    lastQuizResult = result;
    const passed   = result.percentage >= 70;

    resultsContainer.innerHTML = `
        <div class="results-summary">
            <h2>Quiz Completed!</h2>
            <div class="score-display ${passed ? 'passed' : 'failed'}">
                ${result.percentage.toFixed(1)}%
            </div>
            <p>${passed
                ? 'Congratulations! You passed the quiz.'
                : 'You did not pass. Try again!'}</p>
        </div>
        <div class="result-details">
            <div class="detail-item">
                <div class="detail-value">${result.correctAnswers}</div>
                <div class="detail-label">Correct Answers</div>
            </div>
            <div class="detail-item">
                <div class="detail-value">${result.totalQuestions}</div>
                <div class="detail-label">Total Questions</div>
            </div>
            <div class="detail-item">
                <div class="detail-value">${timerDisplay.textContent.replace('Time: ','')}</div>
                <div class="detail-label">Time Taken</div>
            </div>
        </div>`;

    // Store scoreId on button
    certificateBtn.dataset.scoreId = result.scoreId.toString();

    if (passed) {
        certificateBtn.classList.remove('hidden');
    } else {
        certificateBtn.classList.add('hidden');
    }

    showResultsSection();
}

// ============================================================
// Download certificate
// ============================================================
function downloadCertificate() {
    // Resolve scoreId from button dataset, then fallback to lastQuizResult
    let scoreId = certificateBtn.dataset.scoreId;

    if (!scoreId || scoreId === 'undefined' || scoreId === 'invalid') {
        scoreId = lastQuizResult && lastQuizResult.scoreId
            ? lastQuizResult.scoreId.toString()
            : null;
    }

    const scoreIdNum = parseInt(scoreId);
    if (!scoreId || isNaN(scoreIdNum) || scoreIdNum <= 0) {
        showError('Unable to retrieve score ID. Please retake the quiz.');
        return;
    }

    if (!currentUser || !currentUser.id) {
        showError('Session expired. Please log in again.');
        return;
    }

    const url  = `/QuizEngine/certificate?userId=${currentUser.id}&scoreId=${scoreIdNum}`;
    const link = document.createElement('a');
    link.href     = url;
    link.download = `certificate_${currentUser.name.replace(/\s+/g, '_')}.pdf`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
}

// ============================================================
// Retake quiz
// ============================================================
function retakeQuiz() {
    currentQuestionIndex = 0;
    userAnswers          = {};
    questions            = [];
    lastQuizResult       = null;

    stopTimer();
    startTime = null;
    timerDisplay.textContent = 'Time: 00:00';

    showLoginSection();
    loginForm.reset();
    hideError();
}

// ============================================================
// Timer
// ============================================================
function startTimer() {
    startTime = Date.now();
    timer = setInterval(updateTimer, 1000);
}

function stopTimer() {
    if (timer) { clearInterval(timer); timer = null; }
}

function updateTimer() {
    if (!startTime) return;
    const elapsed  = Math.floor((Date.now() - startTime) / 1000);
    const minutes  = Math.floor(elapsed / 60);
    const seconds  = elapsed % 60;
    timerDisplay.textContent =
        `Time: ${String(minutes).padStart(2,'0')}:${String(seconds).padStart(2,'0')}`;
}

// ============================================================
// Section navigation
// ============================================================
function showLoginSection() {
    loginSection.classList.remove('hidden');
    quizSection.classList.add('hidden');
    resultsSection.classList.add('hidden');
}

function showQuizSection() {
    loginSection.classList.add('hidden');
    quizSection.classList.remove('hidden');
    resultsSection.classList.add('hidden');
}

function showResultsSection() {
    loginSection.classList.add('hidden');
    quizSection.classList.add('hidden');
    resultsSection.classList.remove('hidden');
}

// ============================================================
// Utility
// ============================================================
function showLoading(show) {
    loadingOverlay.classList.toggle('hidden', !show);
}

/**
 * Show an error message.
 * Works on ALL sections by using a toast-style overlay instead of
 * the loginError div (which is hidden during quiz and results).
 */
function showError(message) {
    // Always keep loginError in sync (used during login section)
    loginError.textContent = message;
    loginError.classList.add('show');

    // Also show a floating toast that is visible on every section
    let toast = document.getElementById('globalToast');
    if (!toast) {
        toast = document.createElement('div');
        toast.id = 'globalToast';
        toast.style.cssText =
            'position:fixed;bottom:24px;left:50%;transform:translateX(-50%);' +
            'background:#d32f2f;color:#fff;padding:12px 24px;border-radius:8px;' +
            'font-size:14px;z-index:9999;box-shadow:0 4px 12px rgba(0,0,0,0.3);' +
            'max-width:90vw;text-align:center;';
        document.body.appendChild(toast);
    }
    toast.textContent = message;
    toast.style.display = 'block';

    clearTimeout(toast._hideTimer);
    toast._hideTimer = setTimeout(() => { toast.style.display = 'none'; }, 5000);
}

function hideError() {
    loginError.textContent = '';
    loginError.classList.remove('show');
    const toast = document.getElementById('globalToast');
    if (toast) toast.style.display = 'none';
}

// Expose for inline onchange handlers
window.selectAnswer = selectAnswer;
