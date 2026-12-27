
const API = "";
const MATCH_ID = 1;
const WS_MATCH_ID = "demo";

let token = sessionStorage.getItem("krikbuzzToken");
let currentUser = null;
let latestSeq = 0;
let socket = null;
let reconnectTimer = null;
let authMode = "login";
let isConnecting = false;

const $ = (id) => document.getElementById(id);

async function apiRequest(path, options = {}) {
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };

    if (token) {
        headers.Authorization = `Bearer ${token}`;
    }

    const response = await fetch(`${API}${path}`, {
        ...options,
        headers
    });

    const contentType = response.headers.get("content-type") || "";
    const data = contentType.includes("application/json")
        ? await response.json()
        : await response.text();

    if (!response.ok) {
        const message =
            data?.message ||
            data?.error ||
            (typeof data === "string" ? data : null) ||
            `Request failed (${response.status})`;

        throw new Error(message);
    }

    return data;
}

function showMessage(elementId, message, isError = false) {
    const element = $(elementId);
    element.textContent = message;
    element.style.color = isError ? "#ff5b68" : "#16c784";
}

// ---------------- AUTHENTICATION ----------------

function setAuthMode(mode) {
    authMode = mode;

    $("loginTab").classList.toggle("active", mode === "login");
    $("signupTab").classList.toggle("active", mode === "signup");
    $("nameInput").classList.toggle("hidden", mode !== "signup");
    $("nameInput").required = mode === "signup";
    $("authSubmit").textContent =
        mode === "login" ? "Login" : "Create Account";

    $("authMessage").textContent = "";
}

$("loginTab").addEventListener("click", () => setAuthMode("login"));
$("signupTab").addEventListener("click", () => setAuthMode("signup"));

$("authForm").addEventListener("submit", async (event) => {
    event.preventDefault();

    const email = $("emailInput").value.trim();
    const password = $("passwordInput").value;

    $("authSubmit").disabled = true;
    showMessage("authMessage", "Please wait...");

    try {
        if (authMode === "signup") {
            const name = $("nameInput").value.trim();

            await apiRequest("/api/auth/signup", {
                method: "POST",
                body: JSON.stringify({ name, email, password })
            });
        }

        const result = await apiRequest("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({ email, password })
        });

        await completeLogin(result);

    } catch (error) {
        showMessage("authMessage", error.message, true);
    } finally {
        $("authSubmit").disabled = false;
    }
});

async function completeLogin(result) {
    if (!result || !result.token) {
        throw new Error("Authentication token was not received.");
    }

    token = result.token;
    currentUser = result.user || null;

    sessionStorage.setItem("krikbuzzToken", token);

    $("authSection").classList.add("hidden");
    $("dashboard").classList.remove("hidden");
    $("logoutBtn").classList.remove("hidden");

    await loadDashboard();
    connectWebSocket();
}

$("logoutBtn").addEventListener("click", logout);

function logout() {
    if (socket) {
        socket.onclose = null;
        socket.close();
        socket = null;
    }

    if (reconnectTimer) {
        clearTimeout(reconnectTimer);
        reconnectTimer = null;
    }

    token = null;
    currentUser = null;
    latestSeq = 0;
    isConnecting = false;

    sessionStorage.removeItem("krikbuzzToken");

    $("dashboard").classList.add("hidden");
    $("logoutBtn").classList.add("hidden");
    $("authSection").classList.remove("hidden");
    $("passwordInput").value = "";

    showMessage("authMessage", "You have been logged out.");
}

// ---------------- DASHBOARD ----------------

async function loadDashboard() {
    try {
        await apiRequest("/api/matches");

        await Promise.all([
            loadScoreboard(1),
            loadScoreboard(2),
            loadBalls(),
            loadChat(),
            loadLeaderboard()
        ]);

    } catch (error) {
        console.error("Dashboard error:", error);

        if (error.message.includes("401") ||
            error.message.toLowerCase().includes("unauthorized")) {
            logoutAfterSessionExpiry();
        }
    }
}

function logoutAfterSessionExpiry() {
    token = null;
    sessionStorage.removeItem("krikbuzzToken");

    if (socket) {
        socket.onclose = null;
        socket.close();
        socket = null;
    }

    $("dashboard").classList.add("hidden");
    $("logoutBtn").classList.add("hidden");
    $("authSection").classList.remove("hidden");

    showMessage(
        "authMessage",
        "Your session expired. Please log in again.",
        true
    );
}

// ---------------- SCOREBOARD ----------------

async function loadScoreboard(innings) {
    try {
        const data = await apiRequest(
            `/api/matches/${MATCH_ID}/scoreboard?innings=${innings}`
        );

        if (innings === 1) {
            $("scoreValue").textContent =
                `${data.runs}/${data.wickets}`;

            $("oversValue").textContent = data.overs;
            $("runRateValue").textContent =
                Number(data.runRate).toFixed(2);

        } else {
            $("secondScoreValue").textContent =
                `${data.runs}/${data.wickets}`;

            $("secondOversValue").textContent = data.overs;
            $("secondRunRateValue").textContent =
                Number(data.runRate).toFixed(2);
        }

    } catch (error) {
        console.error("Scoreboard error:", error);
    }
}

// ---------------- BALL FEED ----------------

async function loadBalls() {
    try {
        const data = await apiRequest(
            `/api/matches/${MATCH_ID}/balls?since=0`
        );

        const balls = Array.isArray(data)
            ? data
            : (data.balls || []);

        if (balls.length === 0) {
            $("ballFeed").textContent =
                "No ball updates available yet.";

            $("latestCommentary").textContent =
                "Waiting for live commentary.";

            return;
        }

        latestSeq = Math.max(
            latestSeq,
            ...balls.map(ball => Number(ball.seq || 0))
        );

        const recentBalls = balls.slice(-20);

        renderBallFeed(recentBalls);
        updateLatestCommentary(balls);
        updateUpcomingOver(balls);

    } catch (error) {
        console.error("Ball feed error:", error);
        $("ballFeed").textContent =
            "Unable to load ball updates.";
    }
}

function renderBallFeed(balls) {
    const container = $("ballFeed");
    container.replaceChildren();

    [...balls].reverse().forEach(ball => {
        const item = document.createElement("div");
        item.className = "ball-item";

        const details = document.createElement("span");

        const overNumber = Number(
            ball.overNumber ?? ball.over ?? 0
        );

        const ballNumber = ball.ballNumber ?? ball.ball;

        details.textContent =
            `Innings ${ball.innings} · Over ${overNumber + 1} · Ball ${ballNumber}`;

        const result = document.createElement("strong");

        const runs =
            Number(ball.runs || 0) + Number(ball.extras || 0);

        result.textContent = ball.wicket
            ? "WICKET"
            : `${runs} RUN${runs === 1 ? "" : "S"}`;

        item.append(details, result);

        if (ball.commentary) {
            const commentary = document.createElement("p");
            commentary.textContent = ball.commentary;
            item.appendChild(commentary);
        }

        container.appendChild(item);
    });
}

function updateLatestCommentary(balls) {
    for (let i = balls.length - 1; i >= 0; i--) {
        if (balls[i].commentary) {
            $("latestCommentary").textContent =
                balls[i].commentary;
            return;
        }
    }

    $("latestCommentary").textContent =
        "Live commentary is being generated...";
}

function updateUpcomingOver(balls) {
    if (!balls.length) return;

    const latestBall = balls[balls.length - 1];

    const latestOver = Number(
        latestBall.overNumber ?? latestBall.over ?? 0
    );

    // Backend uses zero-based over numbering.
    $("predictionOver").value = latestOver + 1;
}

// ---------------- WEBSOCKET ----------------

function connectWebSocket() {
    if (!token || isConnecting) return;

    if (socket && socket.readyState === WebSocket.OPEN) {
        return;
    }

    isConnecting = true;

    const protocol =
        window.location.protocol === "https:" ? "wss:" : "ws:";

    const wsUrl =
        `${protocol}//${window.location.host}/ws?matchId=${WS_MATCH_ID}&since=${latestSeq}`;

    socket = new WebSocket(wsUrl);

    socket.onopen = () => {
        isConnecting = false;
        console.log("Krikbuzz WebSocket connected.");
    };

    socket.onmessage = async (event) => {
        try {
            const message = JSON.parse(event.data);

            if (message.type === "ball") {
                latestSeq = Math.max(
                    latestSeq,
                    Number(message.seq || 0)
                );

                await Promise.all([
                    loadScoreboard(1),
                    loadScoreboard(2),
                    loadBalls()
                ]);

            } else if (message.type === "chat") {
                addChatMessage(message);
            }

        } catch (error) {
            console.error("WebSocket message error:", error);
        }
    };

    socket.onerror = (error) => {
        console.error("WebSocket error:", error);
    };

    socket.onclose = () => {
        isConnecting = false;
        socket = null;

        if (token) {
            reconnectTimer = setTimeout(() => {
                connectWebSocket();
            }, 2000);
        }
    };
}

// ---------------- PREDICTIONS ----------------

$("predictionForm").addEventListener("submit", async (event) => {
    event.preventDefault();

    const over = Number($("predictionOver").value);
    const bucket = $("predictionBucket").value;

    try {
        await apiRequest(
            `/api/matches/${MATCH_ID}/predictions`,
            {
                method: "POST",
                body: JSON.stringify({
                    innings: 1,
                    over,
                    bucket
                })
            }
        );

        showMessage(
            "predictionMessage",
            "Prediction submitted successfully!"
        );

        await loadLeaderboard();

    } catch (error) {
        showMessage(
            "predictionMessage",
            error.message,
            true
        );
    }
});

// ---------------- LEADERBOARD ----------------

async function loadLeaderboard() {
    try {
        const data = await apiRequest(
            `/api/matches/${MATCH_ID}/leaderboard`
        );

        // Handles both a direct array and wrapped API responses.
        const entries = Array.isArray(data)
            ? data
            : (
                data.value ||
                data.leaderboard ||
                data.content ||
                []
            );

        const container = $("leaderboard");
        container.replaceChildren();

        if (!entries.length) {
            container.textContent =
                "No predictions on the leaderboard yet.";
            return;
        }

        entries.forEach((entry, index) => {
            const row = document.createElement("div");
            row.className = "leaderboard-row";

            const name = document.createElement("span");

            name.textContent =
                `${index + 1}. ${entry.name || entry.userName || "Fan"}`;

            const points = document.createElement("strong");

            points.textContent =
                `${Number(entry.points ?? entry.score ?? 0)} points`;

            row.append(name, points);
            container.appendChild(row);
        });

    } catch (error) {
        console.error("Leaderboard error:", error);

        $("leaderboard").textContent =
            "Unable to load leaderboard.";
    }
}

// ---------------- FAN CHAT ----------------

async function loadChat() {
    try {
        const data = await apiRequest(
            `/api/matches/${MATCH_ID}/chat`
        );

        const messages = Array.isArray(data)
            ? data
            : (data.messages || data.value || []);

        const container = $("chatMessages");
        container.replaceChildren();

        if (!messages.length) {
            container.textContent =
                "No messages yet. Start the conversation!";
            return;
        }

        messages.forEach(addChatMessage);

    } catch (error) {
        console.error("Chat loading error:", error);

        $("chatMessages").textContent =
            "Unable to load chat messages.";
    }
}

function addChatMessage(message) {
    const container = $("chatMessages");

    if (container.textContent.includes(
        "No messages yet. Start the conversation!"
    )) {
        container.replaceChildren();
    }

    const item = document.createElement("div");
    item.className = "chat-item";

    const author = document.createElement("strong");

    author.textContent =
        message.name || message.userName || "Fan";

    const text = document.createElement("p");

    text.textContent =
        message.message || message.text || "";

    const time = document.createElement("small");

    time.textContent = message.createdAt
        ? new Date(message.createdAt).toLocaleTimeString()
        : "Just now";

    item.append(author, text, time);

    container.appendChild(item);
    container.scrollTop = container.scrollHeight;
}

$("chatForm").addEventListener("submit", async (event) => {
    event.preventDefault();

    const messageText = $("chatInput").value.trim();

    if (!messageText) return;

    const sendButton =
        $("chatForm").querySelector("button");

    sendButton.disabled = true;

    try {
        const result = await apiRequest(
            `/api/matches/${MATCH_ID}/chat`,
            {
                method: "POST",
                body: JSON.stringify({
                    text: messageText
                })
            }
        );

        addChatMessage(result);

        $("chatInput").value = "";

        showMessage("chatMessage", "Message sent.");

    } catch (error) {
        showMessage(
            "chatMessage",
            error.message,
            true
        );

    } finally {
        sendButton.disabled = false;
    }
});

// ---------------- ASK THE MATCH ----------------

$("askForm").addEventListener("submit", async (event) => {
    event.preventDefault();

    const question = $("askInput").value.trim();

    if (!question) return;

    const answerBox = $("askAnswer");

    answerBox.classList.remove("hidden");
    answerBox.textContent =
        "Checking stored match data...";

    try {
        const result = await apiRequest(
            `/api/matches/${MATCH_ID}/ask`,
            {
                method: "POST",
                body: JSON.stringify({
                    question
                })
            }
        );

        answerBox.textContent =
            result.answer || "No answer was returned.";

    } catch (error) {
        answerBox.textContent = error.message;
    }
});

// ---------------- APPLICATION START ----------------

async function startApplication() {
    if (!token) return;

    $("authSection").classList.add("hidden");
    $("dashboard").classList.remove("hidden");
    $("logoutBtn").classList.remove("hidden");

    await loadDashboard();
    connectWebSocket();
}

startApplication();
