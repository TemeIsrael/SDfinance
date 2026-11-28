// Lance Vitest en normalisant la lettre de lecteur Windows (c:\ -> C:\).
// Sans cela, depuis un terminal ouvert en « c:\... » (cas du terminal VS Code), Vitest charge
// son propre module deux fois et échoue avec « Vitest failed to find the runner ».
import { spawnSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const cwd = process.cwd().replace(/^([a-z]):/, (_, drive) => `${drive.toUpperCase()}:`)
const vitest = fileURLToPath(new URL('../node_modules/vitest/vitest.mjs', import.meta.url))
  .replace(/^([a-z]):/, (_, drive) => `${drive.toUpperCase()}:`)

const result = spawnSync(process.execPath, [vitest, 'run', ...process.argv.slice(2)], { cwd, stdio: 'inherit' })
process.exit(result.status ?? 1)
