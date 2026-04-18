package com.example.myapplication;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.CountDownTimer;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.view.View;
import android.widget.TextView;

import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.Arrays;
import java.util.Random;

public class GameActivity extends Activity {

    private static final String CATEGORY_GENERAL_KNOWLEDGE = "general knowledge";
    private static final String CATEGORY_TECHNOLOGY = "technology";
    private static final String CATEGORY_HISTORY = "history";
    private static final String CATEGORY_GEOGRAPHY = "geography";
    private static final String CATEGORY_FUN = "fun";
    private static final String CATEGORY_MUSIC = "music";
    private static final String CATEGORY_MOVIE = "movie";
    private static final String CATEGORY_RANDOM = "random";
    private static final String LEVEL_EASY = "easy";
    private static final String LEVEL_MEDIUM = "medium";
    private static final String LEVEL_HARD = "hard";
    private static final String SCORE_PREFS = "quiz_scores";
    private static final int QUESTION_TIME_SECONDS = 10;
    private static final int DEFAULT_QUESTIONS_PER_GAME = 10;
    private static final int POINTS_PER_CORRECT_ANSWER = 10;
    private static final int QUESTIONS_PER_LEVEL_POOL = 20;
    private static final int EASY_START = 0;
    private static final int MEDIUM_START = EASY_START + QUESTIONS_PER_LEVEL_POOL;
    private static final int HARD_START = MEDIUM_START + QUESTIONS_PER_LEVEL_POOL;

    private TextView welcomeText;
    private TextView timerText;
    private CircularProgressIndicator timerCircle;
    private TextView questionText;
    private RadioGroup choicesGroup;
    private RadioButton[] choiceButtons;
    private Button nextButton;
    private Button backButton;
    private QuizQuestion[] currentQuestions;
    private int[] selectedAnswers;
    private int[] answerSecondsLeft;
    private int[] pointsEarned;
    private int currentQuestionIndex = 0;
    private int score = 0;
    private int correctAnswers = 0;
    private int secondsRemaining = QUESTION_TIME_SECONDS;
    private boolean questionLocked = false;
    private boolean isGamePaused = false;
    private CountDownTimer countDownTimer;
    private String selectedCategoryName = "General Knowledge";
    private String selectedLevelName = "Easy";
    private String selectedTypeName = "Multiple Choice";
    private int questionsPerGame = DEFAULT_QUESTIONS_PER_GAME;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);
        NavigationHelper.setupNavBack(this, this::onBackPressed);

        welcomeText = findViewById(R.id.welcome);
        timerText = findViewById(R.id.timerText);
        timerCircle = findViewById(R.id.timerCircle);
        questionText = findViewById(R.id.question1);
        choicesGroup = findViewById(R.id.choicesGroup1);
        choiceButtons = new RadioButton[]{
                findViewById(R.id.choiceA1),
                findViewById(R.id.choiceB1),
                findViewById(R.id.choiceC1),
                findViewById(R.id.choiceD1)
        };

        String category = getIntent().getStringExtra("category");
        if (category == null) {
            category = getIntent().getStringExtra("selectedCategory");
        }
        if (category == null) {
            category = "General Knowledge";
        }
        String level = getIntent().getStringExtra("selectedLevel");
        if (level == null) {
            level = "Easy";
        }
        String selectedType = getIntent().getStringExtra("selectedType");
        if (selectedType != null) {
            selectedTypeName = selectedType;
        }
        int requestedQuestionCount = getIntent().getIntExtra("selectedQuestionCount", DEFAULT_QUESTIONS_PER_GAME);
        questionsPerGame = requestedQuestionCount == 5 ? 5 : DEFAULT_QUESTIONS_PER_GAME;
        selectedCategoryName = category;
        selectedLevelName = level;
        currentQuestions = getQuestionsForCategoryAndLevel(category, level);
        selectedAnswers = new int[currentQuestions.length];
        answerSecondsLeft = new int[currentQuestions.length];
        pointsEarned = new int[currentQuestions.length];
        Arrays.fill(selectedAnswers, -1);
        Arrays.fill(answerSecondsLeft, -1);

        nextButton = findViewById(R.id.nextButton);
        nextButton.setOnClickListener(v -> checkAnswerAndMoveNext());

        backButton = findViewById(R.id.backButton);
        backButton.setEnabled(false);
        backButton.setVisibility(View.GONE);

        Button pauseButton = findViewById(R.id.pauseButton);
        pauseButton.setOnClickListener(v -> showPauseDialog());

        showCurrentQuestion();
    }

    private void showCurrentQuestion() {
        if (currentQuestionIndex >= currentQuestions.length) {
            showFinalScore();
            return;
        }

        questionText.setVisibility(View.VISIBLE);
        questionLocked = false;
        nextButton.setEnabled(true);
        nextButton.setText("Submit & Next");

        QuizQuestion question = currentQuestions[currentQuestionIndex];
        questionText.setText(
                "Question "
                        + (currentQuestionIndex + 1)
                        + "/"
                        + currentQuestions.length
                        + " ("
                        + selectedLevelName
                        + "): "
                        + question.question
        );

        for (int i = 0; i < choiceButtons.length; i++) {
            RadioButton choiceButton = choiceButtons[i];
            choiceButton.setText((char) ('A' + i) + ") " + question.choices[i]);
        }

        choicesGroup.clearCheck();
        if (selectedAnswers[currentQuestionIndex] >= 0) {
            int selectedIndex = selectedAnswers[currentQuestionIndex];
            choicesGroup.check(choiceButtons[selectedIndex].getId());
        }
        welcomeText.setText(
                selectedCategoryName
                        + " | Level: "
                        + selectedLevelName
                        + " | Type: "
                        + selectedTypeName
                        + " | Score: "
                        + score
        );
        startQuestionTimer();
    }

    private void checkAnswerAndMoveNext() {
        if (currentQuestionIndex >= currentQuestions.length || questionLocked || isGamePaused) {
            return;
        }

        int selectedId = choicesGroup.getCheckedRadioButtonId();
        if (selectedId == -1) {
            welcomeText.setText("Please select an answer first.");
            return;
        }

        questionLocked = true;
        stopQuestionTimer();

        int selectedIndex = getSelectedChoiceIndex(selectedId);
        QuizQuestion current = currentQuestions[currentQuestionIndex];
        selectedAnswers[currentQuestionIndex] = selectedIndex;
        answerSecondsLeft[currentQuestionIndex] = secondsRemaining;

        if (selectedIndex == current.correctAnswerIndex) {
            correctAnswers++;
            int questionPoints = calculateQuestionPoints();
            pointsEarned[currentQuestionIndex] = questionPoints;
            score += questionPoints;
            welcomeText.setText("Correct! +" + questionPoints + " points");
        } else {
            pointsEarned[currentQuestionIndex] = 0;
            welcomeText.setText("Incorrect. Correct answer: " + current.choices[current.correctAnswerIndex]);
        }

        currentQuestionIndex++;
        showCurrentQuestion();
    }

    private int getSelectedChoiceIndex(int selectedId) {
        for (int i = 0; i < choiceButtons.length; i++) {
            if (choiceButtons[i].getId() == selectedId) {
                return i;
            }
        }
        return -1;
    }

    private void showFinalScore() {
        stopQuestionTimer();

        StringBuilder summaryBuilder = new StringBuilder();
        for (int i = 0; i < currentQuestions.length; i++) {
            QuizQuestion question = currentQuestions[i];
            int userAnswerIndex = selectedAnswers[i];
            String userAnswerText = userAnswerIndex >= 0
                    ? question.choices[userAnswerIndex]
                    : "No answer selected (Time up)";
            String correctAnswerText = question.choices[question.correctAnswerIndex];

            summaryBuilder.append("Q").append(i + 1).append(" [").append(selectedLevelName).append("]: ").append(question.question).append("\n")
                    .append("Your answer: ").append(userAnswerText).append("\n")
                    .append("Correct answer: ").append(correctAnswerText).append("\n")
                    .append("Time left: ").append(Math.max(answerSecondsLeft[i], 0)).append("s").append("\n")
                    .append("Points: ").append(pointsEarned[i]).append("\n\n");
        }

        String summary = summaryBuilder.toString().trim();

        SharedPreferences preferences = getSharedPreferences(SCORE_PREFS, MODE_PRIVATE);
        String keyPrefix = normalizeCategoryKey(selectedCategoryName) + "_" + normalizeLevelKey(selectedLevelName);
        int maxPoints = getMaxPossiblePoints();
        int previousBest = preferences.getInt(keyPrefix + "_best_score", 0);
        boolean isPersonalBest = score > previousBest;
        int bestScore = Math.max(score, previousBest);

        preferences.edit()
                .putInt(keyPrefix + "_score", score)
                .putInt(keyPrefix + "_best_score", bestScore)
                .putInt(keyPrefix + "_total", maxPoints)
                .apply();

        Intent intent = new Intent(GameActivity.this, GameResultActivity.class);
        intent.putExtra("score", score);
        intent.putExtra("correctAnswers", correctAnswers);
        intent.putExtra("totalQuestions", currentQuestions.length);
        intent.putExtra("maxPoints", maxPoints);
        intent.putExtra("isPersonalBest", isPersonalBest);
        intent.putExtra("summary", summary);
        intent.putExtra("selectedCategory", selectedCategoryName);
        intent.putExtra("selectedLevel", selectedLevelName);
        startActivity(intent);
        finish();
    }

    private String normalizeCategoryKey(String category) {
        return category.trim().toLowerCase().replace(" ", "_");
    }

    private String normalizeLevelKey(String level) {
        return level.trim().toLowerCase();
    }

    private QuizQuestion[] getQuestionsForCategoryAndLevel(String category, String level) {
        String normalized = category.trim().toLowerCase();
        if (normalized.equals(CATEGORY_TECHNOLOGY)) {
            return selectRandomQuestions(extractLevelQuestions(TECHNOLOGY_QUESTIONS, level));
        }
        if (normalized.equals(CATEGORY_HISTORY)) {
            return selectRandomQuestions(getHistoryQuestionsForLevel(level));
        }
        if (normalized.equals(CATEGORY_GEOGRAPHY)) {
            return selectRandomQuestions(getGeographyQuestionsForLevel(level));
        }
        if (normalized.equals(CATEGORY_FUN)) {
            return selectRandomQuestions(getFunQuestionsForLevel(level));
        }
        if (normalized.equals(CATEGORY_MUSIC)) {
            return selectRandomQuestions(getMusicQuestionsForLevel(level));
        }
        if (normalized.equals(CATEGORY_MOVIE)) {
            return selectRandomQuestions(getMovieQuestionsForLevel(level));
        }
        if (normalized.equals(CATEGORY_RANDOM)) {
            return selectRandomQuestions(getRandomQuestionsForLevel(level));
        }
        return selectRandomQuestions(extractLevelQuestions(GENERAL_KNOWLEDGE_QUESTIONS, level));
    }

    private QuizQuestion[] getHistoryQuestionsForLevel(String level) {
        String normalizedLevel = normalizeLevelKey(level);
        if (LEVEL_MEDIUM.equals(normalizedLevel)) {
            return HISTORY_MEDIUM_QUESTIONS;
        }
        if (LEVEL_HARD.equals(normalizedLevel)) {
            return HISTORY_HARD_QUESTIONS;
        }
        return HISTORY_EASY_QUESTIONS;
    }

    private QuizQuestion[] getGeographyQuestionsForLevel(String level) {
        String normalizedLevel = normalizeLevelKey(level);
        if (LEVEL_MEDIUM.equals(normalizedLevel)) {
            return GEOGRAPHY_MEDIUM_QUESTIONS;
        }
        if (LEVEL_HARD.equals(normalizedLevel)) {
            return GEOGRAPHY_HARD_QUESTIONS;
        }
        return GEOGRAPHY_EASY_QUESTIONS;
    }

    private QuizQuestion[] getFunQuestionsForLevel(String level) {
        String normalizedLevel = normalizeLevelKey(level);
        if (LEVEL_MEDIUM.equals(normalizedLevel)) {
            return FUN_MEDIUM_QUESTIONS;
        }
        if (LEVEL_HARD.equals(normalizedLevel)) {
            return FUN_HARD_QUESTIONS;
        }
        return FUN_EASY_QUESTIONS;
    }

    private QuizQuestion[] getMusicQuestionsForLevel(String level) {
        String normalizedLevel = normalizeLevelKey(level);
        if (LEVEL_MEDIUM.equals(normalizedLevel)) {
            return MUSIC_MEDIUM_QUESTIONS;
        }
        if (LEVEL_HARD.equals(normalizedLevel)) {
            return MUSIC_HARD_QUESTIONS;
        }
        return MUSIC_EASY_QUESTIONS;
    }

    private QuizQuestion[] getMovieQuestionsForLevel(String level) {
        String normalizedLevel = normalizeLevelKey(level);
        if (LEVEL_MEDIUM.equals(normalizedLevel)) {
            return MOVIE_MEDIUM_QUESTIONS;
        }
        if (LEVEL_HARD.equals(normalizedLevel)) {
            return MOVIE_HARD_QUESTIONS;
        }
        return MOVIE_EASY_QUESTIONS;
    }

    private QuizQuestion[] getRandomQuestionsForLevel(String level) {
        String normalizedLevel = normalizeLevelKey(level);
        if (LEVEL_MEDIUM.equals(normalizedLevel)) {
            return RANDOM_MEDIUM_QUESTIONS;
        }
        if (LEVEL_HARD.equals(normalizedLevel)) {
            return RANDOM_HARD_QUESTIONS;
        }
        return RANDOM_EASY_QUESTIONS;
    }

    private QuizQuestion[] extractLevelQuestions(QuizQuestion[] source, String level) {
        int start = EASY_START;
        String normalizedLevel = normalizeLevelKey(level);
        if (LEVEL_MEDIUM.equals(normalizedLevel)) {
            start = MEDIUM_START;
        } else if (LEVEL_HARD.equals(normalizedLevel)) {
            start = HARD_START;
        }

        QuizQuestion[] pool = new QuizQuestion[QUESTIONS_PER_LEVEL_POOL];
        for (int i = 0; i < QUESTIONS_PER_LEVEL_POOL; i++) {
            int sourceIndex = (start + i) % source.length;
            pool[i] = source[sourceIndex];
        }
        return pool;
    }

    private QuizQuestion[] selectRandomQuestions(QuizQuestion[] sourcePool) {
        QuizQuestion[] shuffled = Arrays.copyOf(sourcePool, sourcePool.length);
        shuffleQuestions(shuffled);
        if (shuffled.length <= questionsPerGame) {
            return shuffled;
        }

        QuizQuestion[] selected = new QuizQuestion[questionsPerGame];
        System.arraycopy(shuffled, 0, selected, 0, questionsPerGame);
        return selected;
    }

    private void shuffleQuestions(QuizQuestion[] questions) {
        Random random = new Random();
        for (int i = questions.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            QuizQuestion temp = questions[i];
            questions[i] = questions[j];
            questions[j] = temp;
        }
    }

    private int calculateQuestionPoints() {
        return POINTS_PER_CORRECT_ANSWER;
    }

    private int getMaxPossiblePoints() {
        return currentQuestions.length * POINTS_PER_CORRECT_ANSWER;
    }

    private void startQuestionTimer() {
        startQuestionTimer(QUESTION_TIME_SECONDS);
    }

    private void resumeQuestionTimer() {
        startQuestionTimer(Math.max(secondsRemaining, 1));
    }

    private void startQuestionTimer(int startSeconds) {
        stopQuestionTimer();
        secondsRemaining = startSeconds;
        updateTimerUi(secondsRemaining);
        countDownTimer = new CountDownTimer(startSeconds * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                secondsRemaining = (int) Math.ceil(millisUntilFinished / 1000.0);
                updateTimerUi(secondsRemaining);
            }

            @Override
            public void onFinish() {
                secondsRemaining = 0;
                updateTimerUi(0);
                handleTimeUp();
            }
        };
        countDownTimer.start();
    }

    private void updateTimerUi(int secondsLeft) {
        timerText.setText(String.valueOf(secondsLeft));
        int progress = (int) ((secondsLeft * 100f) / QUESTION_TIME_SECONDS);
        timerCircle.setProgress(Math.max(progress, 0));
    }

    private void stopQuestionTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    private void handleTimeUp() {
        if (questionLocked || currentQuestionIndex >= currentQuestions.length || isGamePaused) {
            return;
        }

        questionLocked = true;
        selectedAnswers[currentQuestionIndex] = -1;
        answerSecondsLeft[currentQuestionIndex] = 0;
        pointsEarned[currentQuestionIndex] = 0;
        QuizQuestion current = currentQuestions[currentQuestionIndex];
        welcomeText.setText("Time up! Correct answer: " + current.choices[current.correctAnswerIndex]);
        currentQuestionIndex++;
        showCurrentQuestion();
    }

    private void showPauseDialog() {
        if (currentQuestionIndex >= currentQuestions.length || questionLocked) {
            return;
        }

        isGamePaused = true;
        stopQuestionTimer();

        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_quiz_paused);
        dialog.setCancelable(false);

        TextView resumeAction = dialog.findViewById(R.id.pauseResumeAction);
        TextView newQuizAction = dialog.findViewById(R.id.pauseNewQuizAction);
        TextView exitAction = dialog.findViewById(R.id.pauseExitAction);
        TextView dashboardAction = dialog.findViewById(R.id.pauseDashboardAction);

        resumeAction.setOnClickListener(v -> {
            dialog.dismiss();
            isGamePaused = false;
            resumeQuestionTimer();
        });

        newQuizAction.setOnClickListener(v -> {
            isGamePaused = false;
            Intent intent = new Intent(GameActivity.this, GameActivity.class);
            intent.putExtra("selectedCategory", selectedCategoryName);
            intent.putExtra("selectedLevel", selectedLevelName);
            startActivity(intent);
            finish();
        });

        exitAction.setOnClickListener(v -> {
            isGamePaused = false;
            Intent intent = new Intent(GameActivity.this, CategoryActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        dashboardAction.setOnClickListener(v -> {
            dialog.dismiss();
            Intent intent = new Intent(GameActivity.this, DashboardActivity.class);
            intent.putExtra("selectedCategory", selectedCategoryName);
            intent.putExtra("selectedLevel", selectedLevelName);
            intent.putExtra("openedFromGame", true);
            startActivity(intent);
        });

        dialog.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isGamePaused && currentQuestionIndex < currentQuestions.length && !questionLocked) {
            isGamePaused = false;
            resumeQuestionTimer();
        }
    }

    @Override
    protected void onDestroy() {
        stopQuestionTimer();
        super.onDestroy();
    }

    private static QuizQuestion q(String question, String a, String b, String c, String d, int correctAnswerIndex) {
        return new QuizQuestion(question, new String[]{a, b, c, d}, correctAnswerIndex);
    }

    private static class QuizQuestion {
        final String question;
        final String[] choices;
        final int correctAnswerIndex;

        QuizQuestion(String question, String[] choices, int correctAnswerIndex) {
            this.question = question;
            this.choices = choices;
            this.correctAnswerIndex = correctAnswerIndex;
        }
    }

    private static final QuizQuestion[] GENERAL_KNOWLEDGE_QUESTIONS = new QuizQuestion[]{
            q("What is the capital of France?", "Berlin", "Madrid", "Paris", "Rome", 2),
            q("Which planet is known as the Red Planet?", "Venus", "Mars", "Jupiter", "Mercury", 1),
            q("How many continents are there?", "5", "6", "7", "8", 2),
            q("Which ocean is the largest?", "Atlantic", "Indian", "Arctic", "Pacific", 3),
            q("Who wrote Hamlet?", "Charles Dickens", "William Shakespeare", "Jane Austen", "Mark Twain", 1),
            q("What is the boiling point of water at sea level?", "90 C", "95 C", "100 C", "110 C", 2),
            q("Which country is famous for the pyramids of Giza?", "Mexico", "Peru", "Egypt", "Jordan", 2),
            q("What is the chemical symbol for gold?", "Go", "Ag", "Au", "Gd", 2),
            q("Which language has the most native speakers?", "English", "Spanish", "Mandarin Chinese", "Hindi", 2),
            q("Who painted the Mona Lisa?", "Van Gogh", "Picasso", "Leonardo da Vinci", "Michelangelo", 2),
            q("Which gas do plants absorb from the atmosphere?", "Oxygen", "Nitrogen", "Carbon Dioxide", "Hydrogen", 2),
            q("What is the largest mammal?", "Elephant", "Blue Whale", "Giraffe", "Hippopotamus", 1),
            q("Which country hosted the 2016 Summer Olympics?", "China", "Brazil", "UK", "Japan", 1),
            q("What is the square root of 144?", "10", "11", "12", "13", 2),
            q("Who developed the theory of relativity?", "Newton", "Einstein", "Tesla", "Galileo", 1),
            q("Which instrument has keys, pedals, and strings?", "Guitar", "Violin", "Piano", "Flute", 2),
            q("Which desert is the largest hot desert?", "Gobi", "Kalahari", "Sahara", "Atacama", 2),
            q("How many days are in a leap year?", "364", "365", "366", "367", 2),
            q("What is the hardest natural substance?", "Gold", "Diamond", "Iron", "Quartz", 1),
            q("Which country is known as the Land of the Rising Sun?", "South Korea", "China", "Japan", "Thailand", 2),
            q("Which organ pumps blood through the body?", "Liver", "Brain", "Heart", "Lung", 2),
            q("What is the smallest prime number?", "0", "1", "2", "3", 2),
            q("Which city is known as the Big Apple?", "Los Angeles", "New York City", "Chicago", "Miami", 1),
            q("Which is the longest river in the world (commonly taught)?", "Nile", "Amazon", "Yangtze", "Mississippi", 0),
            q("Who wrote Pride and Prejudice?", "Jane Austen", "Emily Bronte", "George Eliot", "Virginia Woolf", 0),
            q("Which vitamin is produced when skin is exposed to sunlight?", "Vitamin A", "Vitamin B12", "Vitamin C", "Vitamin D", 3),
            q("What is the main gas in Earth's atmosphere?", "Oxygen", "Carbon Dioxide", "Nitrogen", "Helium", 2),
            q("How many sides does a hexagon have?", "5", "6", "7", "8", 1),
            q("Which country gifted the Statue of Liberty to the US?", "France", "Germany", "Canada", "Spain", 0),
            q("Who was the first person to walk on the moon?", "Buzz Aldrin", "Yuri Gagarin", "Neil Armstrong", "Michael Collins", 2),
            q("What is H2O commonly called?", "Hydrogen Peroxide", "Salt", "Water", "Ozone", 2),
            q("Which continent is Kenya in?", "Asia", "Africa", "Europe", "South America", 1),
            q("What is the currency of Japan?", "Won", "Yuan", "Yen", "Ringgit", 2),
            q("Which blood type is known as the universal donor?", "AB+", "O-", "A+", "B-", 1),
            q("How many players are on a soccer team on the field?", "9", "10", "11", "12", 2),
            q("Which famous scientist introduced gravity with the falling apple story?", "Albert Einstein", "Isaac Newton", "Stephen Hawking", "Galileo", 1),
            q("Which country has Ottawa as its capital?", "Australia", "Canada", "UK", "Ireland", 1),
            q("Which is the smallest continent?", "Europe", "Australia", "Antarctica", "South America", 1),
            q("Which layer protects Earth from UV radiation?", "Troposphere", "Ozone layer", "Mesosphere", "Ionosphere", 1),
            q("What is the freezing point of water?", "-10 C", "0 C", "10 C", "32 C", 1)
    };

    private static final QuizQuestion[] TECHNOLOGY_QUESTIONS = new QuizQuestion[]{
            q("What does CPU stand for?", "Central Processing Unit", "Computer Power Unit", "Central Program Utility", "Compute Performance Unit", 0),
            q("What does RAM stand for?", "Read Access Memory", "Random Access Memory", "Rapid Array Module", "Run-time Active Memory", 1),
            q("Which company developed Android?", "Apple", "Microsoft", "Google", "IBM", 2),
            q("What does HTML stand for?", "HyperText Markup Language", "HighText Machine Language", "Hyper Transfer Markdown Language", "Home Tool Markup Language", 0),
            q("What does CSS mainly control?", "Database queries", "Page styling", "Network routing", "File compression", 1),
            q("What does HTTP stand for?", "HyperText Transfer Protocol", "High Transmission Text Process", "Hyper Tool Transfer Program", "Host Transfer Type Protocol", 0),
            q("Which protocol is commonly used to secure web traffic?", "FTP", "SSH", "HTTPS", "SMTP", 2),
            q("What is the brain of the computer?", "GPU", "SSD", "CPU", "RAM", 2),
            q("Which is an operating system?", "Chrome", "Linux", "Intel", "Oracle", 1),
            q("What does AI stand for?", "Automated Interface", "Artificial Intelligence", "Advanced Internet", "Algorithmic Integration", 1),
            q("What does API stand for?", "Application Programming Interface", "Applied Program Internet", "App Process Integration", "Automated Protocol Interface", 0),
            q("Which data structure uses FIFO order?", "Stack", "Queue", "Tree", "Graph", 1),
            q("Which data structure uses LIFO order?", "Queue", "Stack", "Heap", "List", 1),
            q("Which language is primarily used for Android development today?", "Swift", "Kotlin", "Ruby", "Go", 1),
            q("What is Git mainly used for?", "Image editing", "Version control", "Video streaming", "Database hosting", 1),
            q("Which command downloads a GitHub repo locally?", "git commit", "git clone", "git push", "git merge", 1),
            q("What is a bug in software?", "A hardware port", "A design document", "An error or flaw", "A security certificate", 2),
            q("What does SQL stand for?", "Structured Query Language", "Simple Query Link", "System Queue Language", "Sequential Question Logic", 0),
            q("Which SQL statement reads data?", "INSERT", "DELETE", "SELECT", "UPDATE", 2),
            q("Which SQL statement modifies existing rows?", "SELECT", "UPDATE", "CREATE", "DROP", 1),
            q("What does URL stand for?", "Universal Resource Locator", "Uniform Resource Locator", "Unified Routing Link", "Universal Routing Language", 1),
            q("Which device forwards packets between networks?", "Switch", "Router", "Monitor", "Printer", 1),
            q("What does DNS do?", "Stores files", "Translates domain names to IP addresses", "Encrypts passwords", "Compiles code", 1),
            q("What is cloud computing?", "Using remote servers over the internet", "Only running code on laptops", "Computer cooling systems", "A coding language", 0),
            q("Which is a NoSQL database?", "PostgreSQL", "MySQL", "MongoDB", "SQLite", 2),
            q("What does IDE stand for?", "Integrated Development Environment", "Internet Data Engine", "Internal Debug Extension", "Integrated Data Encoder", 0),
            q("Which keyword creates a class in Java?", "function", "class", "def", "struct", 1),
            q("What does JVM stand for?", "Java Variable Manager", "Java Virtual Machine", "Joint Vector Module", "Java Verified Model", 1),
            q("Which complexity is typically considered efficient for sorting large lists?", "O(n!)", "O(n^2)", "O(n log n)", "O(2^n)", 2),
            q("What is two-factor authentication?", "Using two passwords", "Using password plus another verification method", "Logging in twice", "Using two devices always", 1),
            q("Which file format is commonly used for structured web APIs?", "CSV", "JSON", "BMP", "EXE", 1),
            q("What is an IP address used for?", "Decorating web pages", "Identifying devices on a network", "Compressing files", "Editing images", 1),
            q("Which language runs natively in web browsers?", "C#", "Python", "JavaScript", "Java", 2),
            q("What does UI stand for?", "User Interface", "Universal Internet", "Unified Input", "User Integration", 0),
            q("What does UX focus on?", "Hardware speed", "User experience", "Network uptime", "Disk size", 1),
            q("What is phishing?", "A backup strategy", "A social engineering attack", "A file system", "A compiler warning", 1),
            q("Which command uploads local commits to remote repo?", "git add", "git push", "git pull", "git status", 1),
            q("Which one is a mobile app framework?", "React Native", "Photoshop", "Blender", "Notepad", 0),
            q("What is encryption?", "Converting data into unreadable format without key", "Deleting data permanently", "Sorting data", "Compressing images", 0),
            q("What does VPN stand for?", "Virtual Private Network", "Verified Public Node", "Visual Protocol Network", "Variable Private Node", 0)
    };

    private static final QuizQuestion[] CLEAN_CODE_QUESTIONS = new QuizQuestion[]{
            q("What is a key goal of clean code?", "Short commits only", "Readable and maintainable code", "No comments ever", "Using advanced syntax", 1),
            q("What should variable names be?", "Very short", "Meaningful and clear", "Random", "Only single letters", 1),
            q("What does SRP stand for in SOLID?", "Single Responsibility Principle", "Simple Resource Policy", "Standard Runtime Practice", "Shared Responsibility Protocol", 0),
            q("A function should ideally do what?", "Many related tasks", "One clear thing", "Only database work", "Only UI work", 1),
            q("What is code smell?", "Compiler optimization", "A sign of possible design problems", "A runtime package", "A testing framework", 1),
            q("Why avoid duplicated code?", "It always runs slower", "It increases maintenance cost and inconsistency risk", "It breaks git", "It reduces memory", 1),
            q("What is refactoring?", "Adding features quickly", "Changing code structure without changing behavior", "Deleting tests", "Changing programming language", 1),
            q("When should you write tests?", "Only after release", "As part of development", "Only for UI", "Never", 1),
            q("What makes comments useful?", "Explaining obvious code", "Explaining intent or non-obvious decisions", "Repeating method names", "Replacing documentation", 1),
            q("What is high cohesion?", "Module has unrelated responsibilities", "Module responsibilities are closely related", "No classes", "All static methods", 1),
            q("What is low coupling?", "Components are independent with minimal dependencies", "Everything uses global variables", "Many inheritance chains", "One giant class", 0),
            q("What is a magic number?", "A very big integer", "A hardcoded unexplained numeric literal", "A random seed", "A checksum", 1),
            q("How should methods be named?", "Brief but ambiguous", "Descriptive of behavior", "Only with abbreviations", "With random suffixes", 1),
            q("What is the benefit of small classes?", "Harder to test", "Easier to understand and maintain", "Always faster runtime", "Needs fewer files always", 1),
            q("What does DRY stand for?", "Do Repeat Yourself", "Don't Repeat Yourself", "Data Resource Yield", "Direct Refactor Yield", 1),
            q("What does KISS stand for?", "Keep It Simple, Stupid", "Keep It Safe and Structured", "Known Interface Stable System", "Kind Input Safe Setup", 0),
            q("What should you avoid in method parameters?", "Clear types", "Too many parameters", "Using objects", "Default values", 1),
            q("Why use constants for repeated values?", "To hide intent", "To avoid typos and ease changes", "To increase file size", "To skip tests", 1),
            q("What is the Open/Closed Principle?", "Classes should be open for extension, closed for modification", "Classes should never change", "Code must be public", "Methods should be static", 0),
            q("What is defensive programming?", "Ignoring invalid input", "Anticipating and safely handling unexpected states", "Using only private methods", "Avoiding exceptions always", 1),
            q("What should a good commit message describe?", "Only ticket number", "What changed and why", "Just author name", "Only date", 1),
            q("Why keep functions short?", "Compiler requires it", "Improves readability and focus", "Reduces app size always", "Prevents bugs automatically", 1),
            q("What is a side effect in a function?", "Returning a value", "Changing state outside its scope unexpectedly", "Using parameters", "Throwing compile errors", 1),
            q("Why avoid global mutable state?", "It improves readability", "It makes reasoning/testing harder", "It improves encapsulation", "It reduces dependencies", 1),
            q("What is a pure function?", "Writes files", "Deterministic output, no side effects", "Always async", "Only returns void", 1),
            q("What should exception messages include?", "No context", "Useful context for debugging", "Random IDs only", "Only stack trace", 1),
            q("What is technical debt?", "Code that compiles slowly", "Future cost from quick or poor design choices", "Paid software license", "Security token", 1),
            q("How often should dead code be removed?", "Never", "Regularly when confirmed unused", "Only yearly", "Only in major releases", 1),
            q("Why separate business logic from UI logic?", "To make code harder", "To improve testability and maintainability", "To reduce features", "No reason", 1),
            q("What does YAGNI mean?", "You Aren't Gonna Need It", "You Always Generate New Interfaces", "Yield A Generic Node Input", "Your App Gets New Integrations", 0),
            q("Good error handling should do what?", "Hide all exceptions", "Fail silently", "Handle expected failures clearly", "Restart app immediately", 2),
            q("What is naming consistency?", "Using random styles", "Using uniform conventions across codebase", "Changing style weekly", "Using all caps for variables", 1),
            q("How should boolean variables be named?", "As nouns only", "As questions/conditions (is, has, can)", "Single letters", "With numbers", 1),
            q("When reviewing code, priority should be?", "File length", "Correctness, clarity, maintainability", "Author seniority", "Whitespace only", 1),
            q("What is encapsulation?", "Exposing all fields publicly", "Hiding internal details behind clear interfaces", "Using only static methods", "Removing constructors", 1),
            q("What does idempotent operation mean?", "Returns random output", "Same effect when executed multiple times", "Runs only once", "Must be asynchronous", 1),
            q("Why prefer composition over deep inheritance?", "Composition is always shorter", "It reduces rigidity and improves flexibility", "Inheritance is deprecated", "Composition is faster always", 1),
            q("What should TODO comments include?", "No details", "Actionable context or ticket reference", "Emoji only", "Author nickname only", 1),
            q("What is a regression bug?", "A brand-new feature", "Previously working behavior that breaks", "A syntax warning", "A UI color issue only", 1),
            q("What is the value of code formatting standards?", "No value", "Consistent readability and easier collaboration", "Only for junior developers", "Only for open source", 1)
    };

    private static final QuizQuestion[] HISTORY_EASY_QUESTIONS = new QuizQuestion[]{
            q("Who was the first President of the Philippines?", "Emilio Aguinaldo", "Manuel L. Quezon", "Jose Rizal", "Andres Bonifacio", 0),
            q("What year did the Philippines gain independence from Spain?", "1896", "1898", "1901", "1946", 1),
            q("Who is known as the National Hero of the Philippines?", "Andres Bonifacio", "Emilio Jacinto", "Jose Rizal", "Apolinario Mabini", 2),
            q("What was the name of the ship that brought Ferdinand Magellan to the Philippines?", "Victoria", "Santa Maria", "Trinidad", "Concepcion", 2),
            q("Where was the first mass in the Philippines held?", "Cebu", "Manila", "Limasawa", "Palawan", 2),
            q("Who led the Katipunan?", "Jose Rizal", "Andres Bonifacio", "Emilio Aguinaldo", "Antonio Luna", 1),
            q("What is the old name of the Philippines?", "Las Islas Filipinas", "Maharlika", "Luzviminda", "Pearl of the East", 0),
            q("Who wrote Noli Me Tangere?", "Andres Bonifacio", "Emilio Aguinaldo", "Jose Rizal", "Marcelo H. del Pilar", 2),
            q("When did World War II end?", "1942", "1945", "1939", "1950", 1),
            q("Who discovered the Philippines for Spain?", "Christopher Columbus", "Ferdinand Magellan", "Vasco da Gama", "Marco Polo", 1)
    };

    private static final QuizQuestion[] HISTORY_MEDIUM_QUESTIONS = new QuizQuestion[]{
            q("What is the name of the agreement that ended the Spanish-American War?", "Treaty of Manila", "Treaty of Paris", "Treaty of Tordesillas", "Treaty of Versailles", 1),
            q("Who was the first Filipino to circumnavigate the world?", "Antonio Pigafetta", "Enrique of Malacca", "Juan Sebastian Elcano", "Lapulapu", 1),
            q("What year was the Katipunan founded?", "1892", "1896", "1898", "1900", 0),
            q("Who was the leader of the Filipino forces during the Battle of Tirad Pass?", "Antonio Luna", "Gregorio del Pilar", "Emilio Aguinaldo", "Manuel Tinio", 1),
            q("What was the propaganda movement mainly fighting for?", "Independence from America", "Equal rights under Spanish law", "Removal of taxes", "Military power", 1),
            q("What is the name of the newspaper of the Propaganda Movement?", "La Solidaridad", "Kalayaan", "El Renacimiento", "Diario de Manila", 0),
            q("Who is known as the Brains of the Katipunan?", "Andres Bonifacio", "Emilio Jacinto", "Apolinario Mabini", "Graciano Lopez Jaena", 1),
            q("What was the capital of the First Philippine Republic?", "Manila", "Cebu", "Malolos", "Cavite", 2),
            q("Who was the first Civil Governor of the Philippines under American rule?", "William Howard Taft", "Douglas MacArthur", "Arthur MacArthur", "Theodore Roosevelt", 0),
            q("What event marked the start of the Philippine Revolution?", "Cry of Pugad Lawin", "Battle of Mactan", "Declaration of Independence", "EDSA Revolution", 0)
    };

    private static final QuizQuestion[] HISTORY_HARD_QUESTIONS = new QuizQuestion[]{
            q("What was the real intention of the Spanish in colonizing the Philippines?", "Trade only", "Spread of religion and control", "Tourism", "Education", 1),
            q("Who betrayed Andres Bonifacio leading to his execution?", "Antonio Luna", "Emilio Aguinaldo", "Apolinario Mabini", "Gregorio del Pilar", 1),
            q("What was the name of the government established by Aguinaldo in 1897?", "Biak-na-Bato Republic", "Malolos Republic", "Katipunan Government", "Commonwealth Government", 0),
            q("Who translated Rizal's works into Tagalog and spread them secretly?", "Emilio Jacinto", "Andres Bonifacio", "Marcelo H. del Pilar", "Graciano Lopez Jaena", 1),
            q("What is the significance of the Pact of Biak-na-Bato?", "End of Spanish rule", "Temporary truce between Filipinos and Spain", "Start of American rule", "Declaration of independence", 1),
            q("Who was the last Spanish Governor-General of the Philippines?", "Basilio Augustin", "Diego de los Rios", "Narciso Claveria", "Ramon Blanco", 1),
            q("What was the main goal of the Katipunan?", "Reform government", "Gain independence from Spain", "Support Spain", "Trade expansion", 1),
            q("Who is known as the Sublime Paralytic?", "Emilio Aguinaldo", "Andres Bonifacio", "Apolinario Mabini", "Jose Rizal", 2),
            q("What document declared Philippine independence in 1898?", "Malolos Constitution", "Kartilya ng Katipunan", "Act of Independence", "Philippine Declaration of Independence", 3),
            q("Where was the Malolos Constitution inaugurated?", "Cavite", "Manila", "Bulacan", "Pampanga", 2)
    };

    private static final QuizQuestion[] GEOGRAPHY_EASY_QUESTIONS = new QuizQuestion[]{
            q("What is the capital of the Philippines?", "Cebu", "Davao", "Manila", "Baguio", 2),
            q("Which ocean is the largest?", "Atlantic Ocean", "Indian Ocean", "Pacific Ocean", "Arctic Ocean", 2),
            q("What continent is the Philippines part of?", "Europe", "Asia", "Africa", "Australia", 1),
            q("What is the longest river in the world?", "Amazon River", "Nile River", "Yangtze River", "Mississippi River", 1),
            q("What is the capital of Japan?", "Osaka", "Kyoto", "Tokyo", "Hiroshima", 2),
            q("What country is known as the Land of the Rising Sun?", "China", "Japan", "Korea", "Thailand", 1),
            q("Which is the smallest continent?", "Europe", "Australia", "Antarctica", "South America", 1),
            q("What is the largest country in the world?", "USA", "China", "Russia", "Canada", 2),
            q("Which desert is the largest in the world?", "Sahara Desert", "Gobi Desert", "Arabian Desert", "Kalahari Desert", 0),
            q("What is the capital of France?", "Rome", "Madrid", "Berlin", "Paris", 3)
    };

    private static final QuizQuestion[] GEOGRAPHY_MEDIUM_QUESTIONS = new QuizQuestion[]{
            q("Which country has the most islands in the world?", "Philippines", "Indonesia", "Sweden", "Japan", 2),
            q("What is the longest river in Asia?", "Mekong River", "Ganges River", "Yangtze River", "Indus River", 2),
            q("Which mountain is the highest in the world?", "Mount Everest", "K2", "Mount Fuji", "Mount Kilimanjaro", 0),
            q("What is the capital of Australia?", "Sydney", "Melbourne", "Canberra", "Brisbane", 2),
            q("Which country borders the Philippines to the south?", "China", "Indonesia", "Japan", "Vietnam", 1),
            q("What is the largest lake in the world?", "Lake Superior", "Lake Victoria", "Caspian Sea", "Lake Baikal", 2),
            q("Which continent has the most countries?", "Asia", "Europe", "Africa", "South America", 2),
            q("What is the capital of Canada?", "Toronto", "Vancouver", "Ottawa", "Montreal", 2),
            q("Which country is both in Europe and Asia?", "Turkey", "Egypt", "India", "Brazil", 0),
            q("What is the deepest ocean?", "Atlantic Ocean", "Pacific Ocean", "Indian Ocean", "Arctic Ocean", 1)
    };

    private static final QuizQuestion[] GEOGRAPHY_HARD_QUESTIONS = new QuizQuestion[]{
            q("What is the smallest country in the world?", "Monaco", "Vatican City", "San Marino", "Liechtenstein", 1),
            q("Which river flows through the most countries?", "Amazon River", "Danube River", "Nile River", "Yangtze River", 1),
            q("What is the capital of Kazakhstan?", "Almaty", "Astana", "Tashkent", "Bishkek", 1),
            q("Which desert is the coldest in the world?", "Sahara Desert", "Gobi Desert", "Antarctic Desert", "Arabian Desert", 2),
            q("What is the longest mountain range in the world?", "Himalayas", "Andes", "Rockies", "Alps", 1),
            q("Which country has no rivers?", "Saudi Arabia", "Libya", "Kuwait", "Oman", 0),
            q("What is the capital of Iceland?", "Oslo", "Helsinki", "Reykjavik", "Copenhagen", 2),
            q("Which ocean surrounds the Maldives?", "Pacific Ocean", "Atlantic Ocean", "Indian Ocean", "Arctic Ocean", 2),
            q("What is the largest peninsula in the world?", "Arabian Peninsula", "Iberian Peninsula", "Scandinavian Peninsula", "Korean Peninsula", 0),
            q("Which country has the most time zones?", "USA", "Russia", "China", "France", 3)
    };

    private static final QuizQuestion[] FUN_EASY_QUESTIONS = new QuizQuestion[]{
            q("Why did the student eat his homework?", "He was hungry", "The teacher said it was a piece of cake", "He forgot lunch", "He likes paper", 1),
            q("Why did the computer go to the doctor?", "It had a virus", "It was tired", "It broke", "It was old", 0),
            q("Why don't skeletons fight each other?", "They are scared", "They have no muscles", "They don't have the guts", "They are lazy", 2),
            q("What do you call fake spaghetti?", "Pasta", "Noodle", "Impasta", "Fake food", 2),
            q("Why did the math book look sad?", "It was tired", "It had too many problems", "It was boring", "It was old", 1),
            q("Why did the scarecrow win an award?", "He was smart", "He was funny", "He was outstanding in his field", "He worked hard", 2),
            q("What do you call cheese that isn't yours?", "Fake cheese", "Nacho cheese", "Mine cheese", "Old cheese", 1),
            q("Why did the bicycle fall over?", "It was broken", "It was lazy", "It was two-tired", "It was old", 2),
            q("Why can't your nose be 12 inches long?", "It's too big", "It becomes a foot", "It's impossible", "It hurts", 1),
            q("Why did the coffee file a police report?", "It was hot", "It was tired", "It got mugged", "It spilled", 2)
    };

    private static final QuizQuestion[] FUN_MEDIUM_QUESTIONS = new QuizQuestion[]{
            q("Why did the tomato turn red?", "It was angry", "It saw the salad dressing", "It was hot", "It was embarrassed", 1),
            q("Why don't eggs tell jokes?", "They are shy", "They don't talk", "They'd crack each other up", "They are boring", 2),
            q("Why did the golfer bring two pairs of pants?", "He was cold", "In case he got a hole in one", "He likes clothes", "He forgot one", 1),
            q("Why did the chicken join a band?", "It was bored", "It had talent", "Because it had drumsticks", "It likes music", 2),
            q("Why did the student bring a ladder to school?", "To clean", "To fix something", "Because he wanted to go to high school", "For fun", 2),
            q("What do you call a sleeping bull?", "Lazy bull", "Big cow", "Bulldozer", "Sleeping cow", 2),
            q("Why did the cookie go to the hospital?", "It was broken", "It felt crummy", "It melted", "It was old", 1),
            q("Why don't programmers like nature?", "It's boring", "Too many bugs", "Too hot", "Too cold", 1),
            q("Why did the clock get kicked out of class?", "It was noisy", "It was late", "It tocked too much", "It broke", 2),
            q("What do you call a bear with no teeth?", "Angry bear", "Baby bear", "Gummy bear", "Old bear", 2)
    };

    private static final QuizQuestion[] FUN_HARD_QUESTIONS = new QuizQuestion[]{
            q("Why don't scientists trust atoms?", "They are small", "They are invisible", "Because they make up everything", "They explode", 2),
            q("Why did the invisible man turn down the job?", "He was busy", "He couldn't see himself doing it", "He was lazy", "He was scared", 1),
            q("Why did the physics teacher break up with the biology teacher?", "No love", "No chemistry", "No time", "No reason", 1),
            q("Why do cows have hooves instead of feet?", "They are big", "They are strong", "Because they lactose", "They walk a lot", 2),
            q("Why did the stadium get hot after the game?", "Too many people", "The sun", "All the fans left", "It was summer", 2),
            q("Why don't fish play basketball?", "They are lazy", "They are slow", "They're afraid of the net", "They can't jump", 2),
            q("Why did the banana go to the doctor?", "It slipped", "It was yellow", "It wasn't peeling well", "It was old", 2),
            q("Why did the smartphone go to school?", "To learn", "To charge", "To improve its cell-f", "To play", 2),
            q("Why did the barber win the race?", "He was fast", "He trained", "He knew a shortcut", "He took a short cut", 3),
            q("Why did the pencil get in trouble?", "It broke", "It was dull", "It made mistakes", "It was noisy", 1)
    };

    private static final QuizQuestion[] MUSIC_EASY_QUESTIONS = new QuizQuestion[]{
            q("How many notes are in a musical scale?", "5", "6", "7", "8", 2),
            q("Which instrument has black and white keys?", "Guitar", "Piano", "Violin", "Drums", 1),
            q("Who is known as the King of Pop?", "Elvis Presley", "Justin Bieber", "Michael Jackson", "Bruno Mars", 2),
            q("What do you call a group of singers?", "Band", "Choir", "Team", "Class", 1),
            q("Which instrument is used to keep rhythm?", "Flute", "Guitar", "Drums", "Violin", 2),
            q("What do you call the speed of music?", "Beat", "Tempo", "Tone", "Pitch", 1),
            q("Which instrument has strings?", "Drum", "Trumpet", "Guitar", "Flute", 2),
            q("What symbol means silence in music?", "Note", "Rest", "Beat", "Tone", 1),
            q("Who sings songs?", "Artist", "Singer", "Dancer", "Player", 1),
            q("What do you call music without singing?", "Vocal", "Instrumental", "Solo", "Band", 1)
    };

    private static final QuizQuestion[] MUSIC_MEDIUM_QUESTIONS = new QuizQuestion[]{
            q("Which instrument is known as the king of instruments?", "Piano", "Organ", "Guitar", "Violin", 1),
            q("What is the highest female singing voice?", "Alto", "Tenor", "Soprano", "Bass", 2),
            q("Which music genre originated in Jamaica?", "Jazz", "Reggae", "Pop", "Rock", 1),
            q("Who is known as the Queen of Pop?", "Beyonce", "Madonna", "Rihanna", "Taylor Swift", 1),
            q("What is the term for a solo singer?", "Band", "Duo", "Soloist", "Choir", 2),
            q("What do you call a repeated part of a song?", "Verse", "Chorus", "Bridge", "Intro", 1),
            q("Which instrument uses a bow?", "Guitar", "Piano", "Violin", "Drums", 2),
            q("What is the lowest male singing voice?", "Tenor", "Alto", "Bass", "Soprano", 2),
            q("What does DJ stand for?", "Disc Jockey", "Drum Jam", "Digital Jam", "Dance Jockey", 0),
            q("What genre is characterized by strong beats and rapping?", "Jazz", "Hip-hop", "Classical", "Country", 1)
    };

    private static final QuizQuestion[] MUSIC_HARD_QUESTIONS = new QuizQuestion[]{
            q("Who composed Fur Elise?", "Mozart", "Beethoven", "Bach", "Chopin", 1),
            q("What is the musical term for getting gradually louder?", "Piano", "Forte", "Crescendo", "Allegro", 2),
            q("What is the standard tuning pitch (A) in Hz?", "400 Hz", "420 Hz", "440 Hz", "460 Hz", 2),
            q("Which composer became deaf later in life?", "Mozart", "Beethoven", "Bach", "Haydn", 1),
            q("What is a pentatonic scale?", "3 notes", "5 notes", "7 notes", "10 notes", 1),
            q("What is the Italian term for fast tempo?", "Largo", "Adagio", "Allegro", "Andante", 2),
            q("What is the role of a conductor?", "Play instruments", "Lead the musicians", "Sing", "Write songs", 1),
            q("What type of instrument is a trumpet?", "String", "Percussion", "Brass", "Woodwind", 2),
            q("What is the term for two notes played together?", "Scale", "Chord", "Beat", "Tone", 1),
            q("What is the highest male voice?", "Bass", "Tenor", "Alto", "Baritone", 1)
    };

    private static final QuizQuestion[] MOVIE_EASY_QUESTIONS = new QuizQuestion[]{
            q("Who is the main character in Harry Potter?", "Ron Weasley", "Harry Potter", "Draco Malfoy", "Dumbledore", 1),
            q("What color is the Hulk?", "Red", "Blue", "Green", "Yellow", 2),
            q("Who is the cowboy in Toy Story?", "Buzz Lightyear", "Woody", "Andy", "Jessie", 1),
            q("Which movie features a talking snowman named Olaf?", "Moana", "Frozen", "Tangled", "Brave", 1),
            q("Who lives in a pineapple under the sea?", "Patrick", "Squidward", "SpongeBob", "Mr. Krabs", 2),
            q("What is the name of the lion in The Lion King?", "Simba", "Mufasa", "Scar", "Nala", 0),
            q("Which superhero can climb walls?", "Iron Man", "Spider-Man", "Hulk", "Thor", 1),
            q("What is the name of the clownfish in Finding Nemo?", "Dory", "Marlin", "Nemo", "Bruce", 2),
            q("Who is the princess in Frozen with ice powers?", "Anna", "Elsa", "Rapunzel", "Belle", 1),
            q("What kind of animal is Po in Kung Fu Panda?", "Tiger", "Panda", "Monkey", "Bear", 1)
    };

    private static final QuizQuestion[] MOVIE_MEDIUM_QUESTIONS = new QuizQuestion[]{
            q("Who directed Titanic?", "Steven Spielberg", "James Cameron", "Christopher Nolan", "Peter Jackson", 1),
            q("What is the name of the fictional African country in Black Panther?", "Zamunda", "Wakanda", "Genosha", "Latveria", 1),
            q("Who plays Iron Man in the Marvel movies?", "Chris Evans", "Robert Downey Jr.", "Chris Hemsworth", "Mark Ruffalo", 1),
            q("What is the highest-grossing movie of all time (before inflation)?", "Avatar", "Titanic", "Avengers: Endgame", "Star Wars", 0),
            q("In Jurassic Park, what kind of creatures are brought back to life?", "Aliens", "Robots", "Dinosaurs", "Monsters", 2),
            q("Who is the main villain in The Avengers?", "Thanos", "Loki", "Ultron", "Red Skull", 1),
            q("What house is Harry Potter sorted into?", "Slytherin", "Hufflepuff", "Ravenclaw", "Gryffindor", 3),
            q("What is the name of the ring in The Lord of the Rings?", "Magic Ring", "One Ring", "Power Ring", "Golden Ring", 1),
            q("Who directed The Dark Knight?", "Zack Snyder", "Christopher Nolan", "Tim Burton", "James Gunn", 1),
            q("What is the name of the ship in Titanic?", "Britannic", "Lusitania", "Titanic", "Queen Mary", 2)
    };

    private static final QuizQuestion[] MOVIE_HARD_QUESTIONS = new QuizQuestion[]{
            q("Who directed Inception?", "James Cameron", "Christopher Nolan", "Steven Spielberg", "Quentin Tarantino", 1),
            q("What year was The Godfather released?", "1970", "1972", "1975", "1980", 1),
            q("Who played the Joker in The Dark Knight?", "Jared Leto", "Heath Ledger", "Joaquin Phoenix", "Jack Nicholson", 1),
            q("What is the name of the AI in 2001: A Space Odyssey?", "Jarvis", "Ultron", "HAL 9000", "Vision", 2),
            q("Which movie features the quote I'll be back?", "RoboCop", "Terminator", "Predator", "Die Hard", 1),
            q("Who directed Pulp Fiction?", "Martin Scorsese", "Quentin Tarantino", "Steven Spielberg", "Guy Ritchie", 1),
            q("What is the name of the hotel in The Shining?", "Grand Hotel", "Overlook Hotel", "Sunset Hotel", "Paradise Hotel", 1),
            q("Which movie won Best Picture at the Oscars in 2020?", "Joker", "Parasite", "1917", "Ford v Ferrari", 1),
            q("Who composed the music for Star Wars?", "Hans Zimmer", "John Williams", "Alan Silvestri", "Howard Shore", 1),
            q("What is the fictional metal in Black Panther?", "Adamantium", "Vibranium", "Kryptonite", "Unobtainium", 1)
    };

    private static final QuizQuestion[] RANDOM_EASY_QUESTIONS = new QuizQuestion[]{
            q("What is 5 + 7?", "10", "11", "12", "13", 2),
            q("Which planet is known as the Red Planet?", "Venus", "Mars", "Jupiter", "Mercury", 1),
            q("What color do you get by mixing red and blue?", "Green", "Orange", "Purple", "Brown", 2),
            q("How many days are in a week?", "5", "6", "7", "8", 2),
            q("Which animal is known as man's best friend?", "Cat", "Dog", "Rabbit", "Horse", 1),
            q("What is the capital of Italy?", "Rome", "Paris", "Madrid", "Lisbon", 0),
            q("Which shape has three sides?", "Square", "Circle", "Triangle", "Rectangle", 2),
            q("What do bees make?", "Milk", "Honey", "Butter", "Wax only", 1),
            q("Which season comes after spring?", "Winter", "Autumn", "Summer", "Rainy", 2),
            q("Which device do you use to call someone?", "Television", "Blender", "Phone", "Printer", 2)
    };

    private static final QuizQuestion[] RANDOM_MEDIUM_QUESTIONS = new QuizQuestion[]{
            q("What is the chemical symbol for sodium?", "So", "S", "Na", "N", 2),
            q("Which country has the city of Barcelona?", "Portugal", "Spain", "Italy", "France", 1),
            q("What is 15% of 200?", "20", "25", "30", "35", 2),
            q("Who painted Starry Night?", "Picasso", "Van Gogh", "Monet", "Da Vinci", 1),
            q("Which organ is responsible for pumping blood?", "Liver", "Brain", "Heart", "Kidney", 2),
            q("In computing, what does CPU stand for?", "Central Process Unit", "Computer Personal Unit", "Central Processing Unit", "Core Processing Utility", 2),
            q("What is the largest mammal?", "Elephant", "Blue whale", "Giraffe", "Orca", 1),
            q("Which language is primarily spoken in Brazil?", "Spanish", "Portuguese", "French", "English", 1),
            q("What is the square root of 169?", "11", "12", "13", "14", 2),
            q("Which gas do humans need to breathe?", "Carbon dioxide", "Oxygen", "Nitrogen", "Helium", 1)
    };

    private static final QuizQuestion[] RANDOM_HARD_QUESTIONS = new QuizQuestion[]{
            q("Which scientist proposed the three laws of motion?", "Albert Einstein", "Isaac Newton", "Galileo Galilei", "Nikola Tesla", 1),
            q("What is the capital of New Zealand?", "Auckland", "Christchurch", "Wellington", "Hamilton", 2),
            q("In which year did the Berlin Wall fall?", "1987", "1988", "1989", "1991", 2),
            q("Which element has the atomic number 79?", "Silver", "Platinum", "Gold", "Mercury", 2),
            q("Which ocean is the deepest?", "Atlantic", "Pacific", "Indian", "Arctic", 1),
            q("What is the value of Pi (up to 2 decimal places)?", "3.12", "3.14", "3.16", "3.18", 1),
            q("Which country hosted the 2008 Summer Olympics?", "Japan", "Brazil", "China", "UK", 2),
            q("What is the hardest natural substance on Earth?", "Iron", "Quartz", "Diamond", "Granite", 2),
            q("Which blood type is known as the universal recipient?", "O-", "AB+", "A+", "B-", 1),
            q("What does WWW stand for?", "World Web Wide", "Wide World Web", "World Wide Web", "Web World Wide", 2)
    };
}


