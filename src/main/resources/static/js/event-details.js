const shareModal = document.getElementById("shareModal");
const copyLinkBtn = document.getElementById("copyLinkBtn");
const eventLinkInput = document.getElementById("eventLink");

shareModal.addEventListener("show.bs.modal", () => {
  const eventUrl = window.location.href;
  eventLinkInput.value = eventUrl;
});

copyLinkBtn.addEventListener("click", () => {
  eventLinkInput.select();
  document.execCommand("copy");
  copyLinkBtn.innerText = "Copied!";
  setTimeout(() => {
    copyLinkBtn.innerText = "Copy Link";
  }, 2000);
});
