/**
 * Proxy config for redirecting relative /ui-api calls to the backend running on port 8097
 *
 * @see https://github.com/chimurai/http-proxy-middleware#options
 */
module.exports = {
  '/prezius-application/ui-api/*': {
    target: 'http://localhost:8097',
    changeOrigin: true,
    secure: false,
    logLevel: 'debug',
  },
};
