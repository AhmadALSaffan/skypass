// Gives this computer's Skypass server its own keys. Supabase's local defaults are the same on every
// computer, so with those anyone who can reach the server could read and change everything.
// Existing keys are kept. Both files are git-ignored. Run by scripts/skypass-server.ps1.
import { generateKeyPairSync, randomBytes, randomUUID } from 'node:crypto'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'

const env = new URL('../supabase/.env', import.meta.url)
const signingKeys = new URL('../supabase/signing_keys.json', import.meta.url)

const random = (bytes) => randomBytes(bytes).toString('base64url')
const wanted = {
  SKYPASS_JWT_SECRET: () => random(48),
  SKYPASS_PUBLISHABLE_KEY: () => `sb_publishable_${random(24)}`,
  SKYPASS_SECRET_KEY: () => `sb_secret_${random(32)}`,
}

let text = existsSync(env) ? readFileSync(env, 'utf8') : ''
for (const [name, make] of Object.entries(wanted)) {
  if (new RegExp(`^${name}=.+`, 'm').test(text)) continue
  if (text && !text.endsWith('\n')) text += '\n'
  text += `${name}=${make()}\n`
  console.log(`Created ${name}`)
}
writeFileSync(env, text)

if (!existsSync(signingKeys)) {
  const jwk = generateKeyPairSync('ec', { namedCurve: 'P-256' }).privateKey.export({ format: 'jwk' })
  const key = { ...jwk, kid: randomUUID(), alg: 'ES256', use: 'sig', key_ops: ['sign', 'verify'], ext: true }
  writeFileSync(signingKeys, JSON.stringify([key], null, 2) + '\n')
  console.log('Created the signing key')
}
