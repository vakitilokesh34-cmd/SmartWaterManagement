/**
 * Smart Water Monitor - Simulation Engine
 * Handles real-time data fetching and simulation of water meter usage.
 */

const SIMULATION_CONFIG = {
    meterId: 1,
    baseReading: 120.00, // Starting reading
    fetchInterval: 3000, // 3 seconds
    simulationInterval: 5000, // 5 seconds
    isRunning: false
};

let fetchTimer = null;
let simulationTimer = null;

// DOM Elements
const elements = {
    todayUsage: document.getElementById('todayUsage'),
    weeklyUsage: document.getElementById('weeklyUsage'),
    projectedBill: document.getElementById('projectedBill'),
    alertCount: document.getElementById('alertCount'),
    simulationStatus: document.getElementById('simulationStatus'),
    btnStart: document.getElementById('btnStart'),
    btnStop: document.getElementById('btnStop')
};

const LOCAL_STATE = {
    todayUsage: 45.50,
    weeklyUsage: 315.00,
    projectedBill: 24.50,
    alertCount: 1
};

/**
 * Fetches dashboard data from the backend or uses local state if backend is offline.
 */
function updateDashboard() {
    fetch('dashboardData')
        .then(response => {
            if (!response.ok) throw new Error("Backend offline");
            return response.json();
        })
        .then(data => updateUI(data))
        .catch(error => {
            console.log('Backend offline, using local simulation mode.');
            updateStatus("Offline Mode", "status-warning");
            updateUI(LOCAL_STATE);
        });
}

function updateUI(data) {
    if (elements.todayUsage) elements.todayUsage.textContent = data.todayUsage.toFixed(2) + ' Liters';
    if (elements.weeklyUsage) elements.weeklyUsage.textContent = data.weeklyUsage.toFixed(2) + ' Liters';
    if (elements.projectedBill) elements.projectedBill.textContent = '$' + data.projectedBill.toFixed(2);
    if (elements.alertCount) elements.alertCount.textContent = data.alertCount;

    const alertCard = document.querySelector('.card.accent-danger');
    if (data.alertCount > 0 && alertCard) {
        alertCard.style.animation = 'pulse 2s infinite';
    } else if (alertCard) {
        alertCard.style.animation = 'none';
    }
}

/**
 * Simulates a meter reading.
 */
function simulateMeterReading() {
    // Increment reading
    const increment = (Math.random() * 4.5) + 0.5;
    SIMULATION_CONFIG.baseReading += increment;

    // Local Update (Offline Mode Support)
    LOCAL_STATE.todayUsage += increment;
    LOCAL_STATE.weeklyUsage += increment;
    LOCAL_STATE.projectedBill += (increment * 0.0025); // Rough calc

    // Trigger spike occasionally
    if (Math.random() > 0.95) {
        SIMULATION_CONFIG.baseReading += 50.0;
        LOCAL_STATE.todayUsage += 50.0;
        LOCAL_STATE.weeklyUsage += 50.0;
        LOCAL_STATE.alertCount++;
        console.log("Simulating SPIKE!");
    }

    const payload = new URLSearchParams();
    payload.append('meterId', SIMULATION_CONFIG.meterId);
    payload.append('readingValue', SIMULATION_CONFIG.baseReading.toFixed(2));

    fetch('logUsage', {
        method: 'POST',
        body: payload
    })
        .then(response => {
            if (response.ok) {
                updateDashboard(); // Refresh from backend
            } else {
                throw new Error("Backend offline");
            }
        })
        .catch(error => {
            console.log('Backend offline. Updating local state.');
            updateUI(LOCAL_STATE);
        });
}

function startSimulation() {
    if (SIMULATION_CONFIG.isRunning) return;

    SIMULATION_CONFIG.isRunning = true;
    updateStatus("Running", "status-safe");

    // Start Loops
    fetchTimer = setInterval(updateDashboard, SIMULATION_CONFIG.fetchInterval);
    simulationTimer = setInterval(simulateMeterReading, SIMULATION_CONFIG.simulationInterval);

    // Disable Start, Enable Stop
    if (elements.btnStart) elements.btnStart.disabled = true;
    if (elements.btnStop) elements.btnStop.disabled = false;
}

function stopSimulation() {
    SIMULATION_CONFIG.isRunning = false;
    updateStatus("Stopped", "status-warning");

    clearInterval(fetchTimer);
    clearInterval(simulationTimer);

    // Enable Start, Disable Stop
    if (elements.btnStart) elements.btnStart.disabled = false;
    if (elements.btnStop) elements.btnStop.disabled = true;
}

function updateStatus(text, className) {
    if (elements.simulationStatus) {
        elements.simulationStatus.textContent = text;
        elements.simulationStatus.className = `status-badge ${className}`;
    }
}

// Initial Load
document.addEventListener('DOMContentLoaded', () => {
    // Attach Event Listeners
    if (elements.btnStart) elements.btnStart.addEventListener('click', startSimulation);
    if (elements.btnStop) elements.btnStop.addEventListener('click', stopSimulation);

    // Initial Fetch
    updateDashboard();
});

// Add pulse animation style
const style = document.createElement('style');
style.textContent = `
@keyframes pulse {
    0% { box-shadow: 0 0 0 0 rgba(220, 53, 69, 0.4); }
    70% { box-shadow: 0 0 0 10px rgba(220, 53, 69, 0); }
    100% { box-shadow: 0 0 0 0 rgba(220, 53, 69, 0); }
}
`;
document.head.appendChild(style);
