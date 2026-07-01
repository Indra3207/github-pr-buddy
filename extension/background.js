/**
 * background.js — The Brain / API Gateway
 * 
 * WHY THIS FILE EXISTS:
 * The background service worker acts as the central hub. It handles long-running
 * tasks, stores state (JWT) securely, and talks to our Spring Boot backend.
 * 
 * LIFECYCLE (Manifest V3):
 * Service workers are ephemeral. They wake up when an event happens (like a message
 * from the popup) and go to sleep when idle. Therefore, DO NOT store variables
 * globally here. Always use chrome.storage.
 */

// Base URL for our Spring Boot API Gateway
const API_BASE_URL = 'http://localhost:8080';
const AUTH_BASE_URL = 'http://localhost:8081'; // Auth service is public for login flow

/**
 * Listen for messages from popup.js
 */
chrome.runtime.onMessage.addListener((request, sender, sendResponse) => {
  
  if (request.action === 'ANALYZE_PR') {
    // 1. Ask for analysis
    handleAnalyzePr(request.payload)
      .then(data => sendResponse({ success: true, data }))
      .catch(error => sendResponse({ success: false, error: error.message }));
    
    return true; // Keep the message channel open for the async response
  }
  
  if (request.action === 'LOGIN') {
    // 2. Handle Login Flow
    handleLogin()
      .then(user => sendResponse({ success: true, user }))
      .catch(error => sendResponse({ success: false, error: error.message }));
      
    return true;
  }
  
  if (request.action === 'LOGOUT') {
    // 3. Handle Logout (Stateless)
    chrome.storage.local.remove(['jwt', 'username'], () => {
      sendResponse({ success: true });
    });
    return true;
  }
});

/**
 * Calls our backend API Gateway to analyze a PR.
 * Injects the JWT token from storage into the Authorization header.
 */
async function handleAnalyzePr(payload) {
  const { jwt } = await chrome.storage.local.get('jwt');
  
  if (!jwt) {
    throw new Error('You must log in first.');
  }

  try {
    const response = await fetch(`${API_BASE_URL}/api/pr/analyze`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${jwt}`
      },
      body: JSON.stringify(payload)
    });

    if (response.status === 401) {
      // Token expired or invalid
      await chrome.storage.local.remove(['jwt', 'username']);
      throw new Error('Session expired. Please log in again.');
    }

    if (!response.ok) {
      const errorData = await response.json().catch(() => ({}));
      throw new Error(errorData.message || 'Failed to analyze PR.');
    }

    return await response.json();
  } catch (error) {
    console.error("API Call Failed:", error);
    throw error;
  }
}

/**
 * Handles the OAuth login flow.
 * In a real production extension, you would use chrome.identity.launchWebAuthFlow.
 * Since we are running locally and learning, we will simulate the flow by opening
 * a tab to trigger the backend auth, then prompting the user to paste the token,
 * or we can fetch a mock token for development. 
 * 
 * For this phase, to keep the connection to Phase 5 clear, we will open the backend login URL.
 */
async function handleLogin() {
  // 1. Fetch the GitHub Auth URL from our Auth Service
  const response = await fetch(`${AUTH_BASE_URL}/api/auth/login`);
  const data = await response.json();
  
  // 2. Open the URL in a new tab for the user to authorize
  chrome.tabs.create({ url: data.loginUrl });
  
  // IMPORTANT NOTE FOR LEARNING:
  // In a full production app, you use chrome.identity.launchWebAuthFlow which 
  // catches the redirect URI silently. Since we are using localhost, we open a tab.
  // The user will be redirected to our backend, which generates the JWT.
  // The backend would typically return the JWT in the URL or a page.
  // For simplicity in this local test, we are just throwing a manual prompt in popup.js
  // or relying on a dedicated web endpoint.
  
  return null; // The popup will handle the UI state
}
