function togglePassword() {
  const input = document.getElementById('password');
  const iconOpen = document.getElementById('iconEyeOpen');
  const iconClosed = document.getElementById('iconEyeClosed');

  if (input.type === 'password') {
    input.type = 'text';
    iconOpen.classList.add('d-none');
    iconClosed.classList.remove('d-none');
  } else {
    input.type = 'password';
    iconOpen.classList.remove('d-none');
    iconClosed.classList.add('d-none');
  }
  window.addEventListener('pageshow', (event) => {
    if (event.persisted) {
      window.location.reload();
    }
  });
}
