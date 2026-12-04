// The court only applies to the Oficialía and Audiencias administrators: Tocas and Peritos serve the whole
// judicial body, so for them the court select is cleared and disabled.
(function () {
  var system = document.getElementById("system");
  var court = document.getElementById("courtCode");
  if (!system || !court) {
    return;
  }
  var NEEDS_COURT = ["OFICIALIA", "AUDIENCIAS"];

  function update() {
    var needsCourt = NEEDS_COURT.indexOf(system.value) >= 0;
    court.disabled = !needsCourt;
    court.required = needsCourt;
    if (!needsCourt) {
      court.value = "";
    }
  }

  system.addEventListener("change", update);
  update();
})();
