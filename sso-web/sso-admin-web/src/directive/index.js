import permission from './permission/index'

export default function setupDirective(app) {
  app.directive('hasPermi', permission)
}