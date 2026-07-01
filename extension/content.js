/**
 * content.js — The Spy
 * 
 * WHY THIS FILE EXISTS:
 * This script is automatically injected into any GitHub Pull Request page
 * (as defined in manifest.json "matches": ["https://github.com/*/*/pull/*"]).
 * 
 * Its sole job is to read the URL and DOM to figure out what PR the user is looking at.
 * It cannot make API calls to our backend (CORS restrictions + missing JWT).
 * 
 * WHEN DOES IT RUN:
 * Every time the user navigates to a PR page.
 */

console.log("GitHub PR Buddy: Content script loaded.");

/**
 * Parses the current URL to extract the repository owner, name, and PR number.
 * Example URL: https://github.com/spring-projects/spring-boot/pull/42
 */
function extractPrInfo() {
  const urlParts = window.location.pathname.split('/');
  
  // path will look like ['', 'spring-projects', 'spring-boot', 'pull', '42']
  if (urlParts.length >= 5 && urlParts[3] === 'pull') {
    return {
      owner: urlParts[1],
      repo: urlParts[2],
      prNumber: parseInt(urlParts[4], 10)
    };
  }
  return null;
}

/**
 * Message Listener
 * 
 * The popup.js will send a message asking "What PR are we on?".
 * This listener catches that message and replies with the extracted info.
 */
chrome.runtime.onMessage.addListener((request, sender, sendResponse) => {
  if (request.action === "GET_PR_INFO") {
    const prInfo = extractPrInfo();
    console.log("Sending PR Info to popup:", prInfo);
    sendResponse(prInfo);
  }
  return true; // Indicates we might send a response asynchronously (though this one is sync)
});
