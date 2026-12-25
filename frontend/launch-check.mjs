// Fails while the site breaks a launch rule. Run: npm run launch-check
// The custom domain and hosting banners must still be checked by hand.
import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs'
import { join } from 'node:path'

const walk = (dir) =>
  readdirSync(dir).flatMap((name) => {
    const path = join(dir, name)
    return statSync(path).isDirectory() ? walk(path) : [path]
  })

const rules = [
  [/\u2014|\u2013/, 'em or en dash'],
  [/\p{Extended_Pictographic}/u, 'emoji'],
  [/999px|9999px/, 'pill shape'],
  [/purple|violet|#863bff|#9135ff/i, 'purple'],
  [/made with ai/i, 'Made with AI tag'],
]
const problems = []
for (const file of ['index.html', 'public/favicon.svg', ...walk('src')]) {
  if (!existsSync(file)) problems.push(`${file} is missing`)
  else
    readFileSync(file, 'utf8').split('\n').forEach((line, i) => {
      for (const [pattern, label] of rules)
        if (pattern.test(line)) problems.push(`${file}:${i + 1} ${label}`)
    })
}
if (/'\[[A-Z]/.test(readFileSync('src/legal.ts', 'utf8')))
  problems.push('src/legal.ts still has [PLACEHOLDERS]')

console.log(problems.join('\n') || 'All automatic checks passed')
process.exit(problems.length ? 1 : 0)
