import { createSvgIconsPlugin } from 'vite-plugin-svg-icons'
import path from 'path'

export default function createSvgIcon(isBuild) {
  return createSvgIconsPlugin({
    iconDirs: [path.resolve(process.cwd(), '../sso-shared/src/assets/icons/svg')],
    symbolId: 'icon-[name]',
    svgoOptions: isBuild
  })
}