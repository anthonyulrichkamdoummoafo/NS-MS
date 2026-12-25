import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { LEGAL } from '../legal'

export function LegalLinks() {
  return (
    <p className="legal-links">
      <Link to="/privacy">Privacy policy</Link>
      <Link to="/terms">Terms and conditions</Link>
    </p>
  )
}

function LegalPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className="legal-page">
      <p><Link to="/">Back to NS-MS</Link></p>
      <h1>{title}</h1>
      <p className="muted">{LEGAL.school}. Last updated: {LEGAL.updated}.</p>
      {children}
      <h2>Contact</h2>
      <p>{LEGAL.school}, {LEGAL.address}. Email: {LEGAL.email}.</p>
      <LegalLinks />
    </main>
  )
}

export function PrivacyPage() {
  return (
    <LegalPage title="Privacy policy">
      <p>NS-MS is the system {LEGAL.school} uses to manage pupils, classes and school fees. The school is responsible for the data in it.</p>
      <h2>Data we record</h2>
      <ul>
        <li>Pupils: name, pupil number, gender, date of birth, classes and school results.</li>
        <li>Parents and guardians: name, relationship to the pupil, email address and phone number.</li>
        <li>Teachers: name, contact details and class assignments.</li>
        <li>Fees: amounts due, payments, payment method, notes and who recorded them.</li>
        <li>Staff accounts: username, encrypted (hashed) password, name, profile picture, role and a log of changes made.</li>
      </ul>
      <h2>Why we use it</h2>
      <p>To enrol pupils, organise classes, record fees, issue receipts and contact parents about their child. We do not sell this data or use it for advertising.</p>
      <h2>Who can see it</h2>
      <p>Only people with a staff account. What they can change depends on their role. The service is hosted by {LEGAL.hosting}. If email is switched on, payment summaries are sent to parents through the school&apos;s email provider.</p>
      <h2>Storage in your browser</h2>
      <p>NS-MS stores your sign-in token, theme, display name and profile picture address in your browser. It uses no advertising or analytics trackers.</p>
      <h2>How long we keep it</h2>
      <p>{LEGAL.retention}</p>
      <h2>Children</h2>
      <p>Most pupils are under 18. The school obtains the consent of a parent or legal guardian where the law requires it.</p>
      <h2>Your rights</h2>
      <p>Under Cameroon&apos;s Law No. 2024/017 on personal data protection, parents and staff may ask to see, correct or delete their data or their child&apos;s data, or object to its use. Some records, such as payments, may have to be kept. Send requests to the contact below.</p>
    </LegalPage>
  )
}

export function TermsPage() {
  return (
    <LegalPage title="Terms and conditions">
      <h2>Who may use NS-MS</h2>
      <p>Only people given an account by {LEGAL.school}. Accounts are personal. Do not share your password.</p>
      <h2>Acceptable use</h2>
      <ul>
        <li>Use pupil, parent and staff data only for your school duties.</li>
        <li>Do not copy or share data outside the school without permission.</li>
        <li>Do not try to reach areas your role does not allow, or disrupt the service.</li>
        <li>Report a lost password or suspected misuse to the school at once.</li>
      </ul>
      <h2>Records and receipts</h2>
      <p>Check entries before saving. If a balance or receipt looks wrong, tell the school office so it can be checked against the school&apos;s records.</p>
      <h2>Availability</h2>
      <p>The service may be unavailable during maintenance, power cuts or network problems.</p>
      <h2>Ending access</h2>
      <p>The school may suspend an account that breaks these terms or when a person leaves the school.</p>
      <h2>Law</h2>
      <p>These terms are governed by the laws of Cameroon.</p>
    </LegalPage>
  )
}
