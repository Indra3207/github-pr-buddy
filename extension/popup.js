/**
 * popup.js — The UI Logic
 * 
 * WHY THIS FILE EXISTS:
 * This handles all interactions inside the popup HTML. It reads button clicks,
 * toggles CSS classes to show/hide sections, and communicates with the
 * Background script (for API calls) and Content script (to read the URL).
 */

document.addEventListener('DOMContentLoaded', async () => {
  
  // 1. DOM Elements
  const loginSection = document.getElementById('login-section');
  const noPrSection = document.getElementById('no-pr-section');
  const appSection = document.getElementById('app-section');
  
  const userInfo = document.getElementById('user-info');
  const usernameDisplay = document.getElementById('username-display');
  
  const loginBtn = document.getElementById('login-btn');
  const logoutBtn = document.getElementById('logout-btn');
  const analyzeBtn = document.getElementById('analyze-btn');
  const refreshBtn = document.getElementById('refresh-btn');
  
  const resultsPanel = document.getElementById('results-panel');
  const loadingSpinner = document.getElementById('loading-spinner');
  const errorBox = document.getElementById('error-box');
  const errorMessage = document.getElementById('error-message');
  
  // Local testing elements
  const devJwtInput = document.getElementById('dev-jwt-input');
  const devSaveJwtBtn = document.getElementById('dev-save-jwt-btn');

  let currentPrInfo = null;

  // 2. Initialization: Check Auth State
  await checkAuthState();

  // 3. Event Listeners
  
  loginBtn.addEventListener('click', () => {
    // Send message to background script to start OAuth
    chrome.runtime.sendMessage({ action: 'LOGIN' });
    // Note: Since we are opening a tab, the user will have to manually paste the JWT 
    // into the dev tool for this specific Phase 5/6 local test setup.
  });

  devSaveJwtBtn.addEventListener('click', async () => {
    const token = devJwtInput.value.trim();
    if (token) {
      await chrome.storage.local.set({ jwt: token, username: 'local-dev-user' });
      devJwtInput.value = '';
      checkAuthState();
    }
  });

  logoutBtn.addEventListener('click', () => {
    chrome.runtime.sendMessage({ action: 'LOGOUT' }, () => {
      checkAuthState();
    });
  });

  analyzeBtn.addEventListener('click', () => {
    if (currentPrInfo) {
      triggerAnalysis(currentPrInfo);
    }
  });

  refreshBtn.addEventListener('click', () => {
    if (currentPrInfo) {
      triggerAnalysis(currentPrInfo);
    }
  });


  // 4. Core Functions

  async function checkAuthState() {
    const data = await chrome.storage.local.get(['jwt', 'username']);
    
    if (data.jwt) {
      // User is logged in
      loginSection.classList.add('hidden');
      userInfo.classList.remove('hidden');
      usernameDisplay.textContent = data.username || 'User';
      
      checkCurrentTab();
    } else {
      // User is logged out
      loginSection.classList.remove('hidden');
      userInfo.classList.add('hidden');
      appSection.classList.add('hidden');
      noPrSection.classList.add('hidden');
    }
  }

  /**
   * Queries the active Chrome tab to see if we are on a GitHub PR.
   * We do this by sending a message to the Content Script injected in that tab.
   */
  async function checkCurrentTab() {
    const tabs = await chrome.tabs.query({ active: true, currentWindow: true });
    if (tabs.length === 0) return;

    const currentTab = tabs[0];
    
    // Check if the URL is GitHub
    if (!currentTab.url || !currentTab.url.includes("github.com")) {
      showNoPrState();
      return;
    }

    // Send a message to the content.js script in the active tab
    chrome.tabs.sendMessage(currentTab.id, { action: "GET_PR_INFO" }, (response) => {
      if (chrome.runtime.lastError) {
        // Content script not loaded or page not fully loaded
        console.warn(chrome.runtime.lastError.message);
        showNoPrState();
        return;
      }

      if (response && response.owner && response.repo && response.prNumber) {
        currentPrInfo = response;
        showAppState(currentPrInfo);
      } else {
        showNoPrState();
      }
    });
  }

  function showNoPrState() {
    noPrSection.classList.remove('hidden');
    appSection.classList.add('hidden');
  }

  function showAppState(prInfo) {
    noPrSection.classList.add('hidden');
    appSection.classList.remove('hidden');
    
    document.getElementById('pr-repo').textContent = `${prInfo.owner}/${prInfo.repo}`;
    document.getElementById('pr-number').textContent = `#${prInfo.prNumber}`;
    
    // Hide old results and reset buttons
    resultsPanel.classList.add('hidden');
    errorBox.classList.add('hidden');
    analyzeBtn.style.display = 'block';
    refreshBtn.style.display = 'none';
  }

  /**
   * Sends the analyze request to the Background script.
   */
  function triggerAnalysis(prInfo) {
    // UI Loading state
    analyzeBtn.disabled = true;
    refreshBtn.disabled = true;
    loadingSpinner.classList.remove('hidden');
    resultsPanel.classList.add('hidden');
    errorBox.classList.add('hidden');

    const payload = {
      owner: prInfo.owner,
      repo: prInfo.repo,
      prNumber: prInfo.prNumber
    };

    chrome.runtime.sendMessage({ action: 'ANALYZE_PR', payload }, (response) => {
      // Reset UI state
      analyzeBtn.disabled = false;
      refreshBtn.disabled = false;
      loadingSpinner.classList.add('hidden');

      if (!response || !response.success) {
        errorBox.classList.remove('hidden');
        errorMessage.textContent = response ? response.error : 'Unknown error occurred.';
        
        // If it was an auth error, reload state
        if (errorMessage.textContent.includes('Session expired')) {
          checkAuthState();
        }
        return;
      }

      // Success! Update DOM with real data
      renderResults(response.data);
    });
  }

  function renderResults(data) {
    resultsPanel.classList.remove('hidden');
    analyzeBtn.style.display = 'none';
    refreshBtn.style.display = 'block';
    
    const scoreEl = document.getElementById('risk-score');
    const levelEl = document.getElementById('risk-level');
    
    scoreEl.textContent = data.riskScore ?? '--';
    
    const level = (data.riskLevel || 'UNKNOWN').toUpperCase();
    levelEl.textContent = level;
    
    // Reset classes
    levelEl.className = 'risk-badge';
    if (level === 'LOW') levelEl.classList.add('low');
    if (level === 'MEDIUM') levelEl.classList.add('medium');
    if (level === 'HIGH') levelEl.classList.add('high');

    document.getElementById('pr-summary').textContent = data.summary || 'No summary available.';
    
    // Optional metadata if backend returned it, otherwise keep fallback
    document.getElementById('pr-state').textContent = data.state || 'OPEN';
    document.getElementById('pr-reviews').textContent = data.reviewCount || '0';
    document.getElementById('pr-author').textContent = data.author || 'unknown';
  }

});
