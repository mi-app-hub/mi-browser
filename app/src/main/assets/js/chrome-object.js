// Chrome's window.chrome, for pages: real Chrome always has it (chrome.app, chrome.csi, chrome.loadTimes), and an
// embedded WebView has none, so some sites take its absence to mean "not Chrome" and refuse to work. Defined only where
// the page has none; nothing in it does anything (they're the same empty answers Chrome gives a page). Every frame, at
// document start (web/PageScripts.chromeObject).
(function () {
  if (window.chrome) return;
  var now = function () { return Date.now() / 1000; };
  var start = now();
  var chrome = {
    app: {
      isInstalled: false,
      InstallState: { DISABLED: 'disabled', INSTALLED: 'installed', NOT_INSTALLED: 'not_installed' },
      RunningState: { CANNOT_RUN: 'cannot_run', READY_TO_RUN: 'ready_to_run', RUNNING: 'running' },
      getDetails: function () { return null; },
      getIsInstalled: function () { return false; },
      runningState: function () { return 'cannot_run'; }
    },
    csi: function () { return { onloadT: Date.now(), pageT: (now() - start) * 1000, startE: start * 1000, tran: 15 }; },
    loadTimes: function () {
      return { requestTime: start, startLoadTime: start, commitLoadTime: start, finishDocumentLoadTime: now(), finishLoadTime: now(),
        firstPaintTime: now(), firstPaintAfterLoadTime: 0, navigationType: 'Other', wasFetchedViaSpdy: true, wasNpnNegotiated: true,
        npnNegotiatedProtocol: 'h2', wasAlternateProtocolAvailable: false, connectionInfo: 'h2' };
    }
  };
  Object.defineProperty(window, 'chrome', { value: chrome, writable: true, configurable: true, enumerable: true });
})();
