// E-mail cez Resend (volitelne). Bez RESEND_API_KEY dostane spravca odkaz a posle ho sam.
async function sendLink(to, subject, link) {
  if (!process.env.RESEND_API_KEY || !process.env.MAIL_FROM) return false;
  const r = await fetch("https://api.resend.com/emails", {method: "POST",
    headers: {Authorization: "Bearer " + process.env.RESEND_API_KEY, "Content-Type": "application/json"},
    body: JSON.stringify({from: process.env.MAIL_FROM, to: [to], subject,
      text: `Heslo si nastavíš na tomto odkaze (platí 24 hodín, dá sa použiť raz):\n${link}\n`})});
  return r.ok;
}
module.exports = {sendLink};
