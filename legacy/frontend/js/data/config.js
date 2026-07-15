// Runtime configuration for the framework-free frontend.
// In local development, mock data is only enabled when this flag is true.
const DAINO_DEV_HOSTS = new Set(['localhost', '127.0.0.1', '::1']);
const DAINO_IS_DEV = DAINO_DEV_HOSTS.has(window.location.hostname);
const DAINO_QUERY = new URLSearchParams(window.location.search);
const DAINO_PROD_API_BASE_URL = 'https://api.daino.cloud';
const DAINO_LOCAL_API_BASE_URL = 'http://127.0.0.1:8082';

function dainoReadBooleanFlag(value){
  if(value == null) return null;
  const normalized = String(value).trim().toLowerCase();
  if(['1', 'true', 'yes', 'on'].includes(normalized)) return true;
  if(['0', 'false', 'no', 'off'].includes(normalized)) return false;
  return null;
}

function dainoStoredFlag(name){
  try{
    return window.localStorage.getItem(name);
  }catch(_error){
    return null;
  }
}

function dainoWriteStoredFlag(name, value){
  try{
    window.localStorage.setItem(name, value);
  }catch(_error){
    // Storage can be unavailable in restricted browser contexts.
  }
}

const DAINO_MOCK_QUERY_FLAG = dainoReadBooleanFlag(DAINO_QUERY.get('mockData'));
if(DAINO_IS_DEV && DAINO_MOCK_QUERY_FLAG !== null){
  dainoWriteStoredFlag('daino.useMockData', String(DAINO_MOCK_QUERY_FLAG));
}

const DAINO_API_QUERY_VALUE = DAINO_QUERY.get('apiBaseUrl');
if(DAINO_IS_DEV && DAINO_API_QUERY_VALUE){
  dainoWriteStoredFlag('daino.apiBaseUrl', DAINO_API_QUERY_VALUE);
}

const DAINO_CONFIG = {
  isDev: DAINO_IS_DEV,
  apiBaseUrl: DAINO_IS_DEV
    ? (dainoStoredFlag('daino.apiBaseUrl') || DAINO_LOCAL_API_BASE_URL)
    : DAINO_PROD_API_BASE_URL,
  useMockData: DAINO_IS_DEV && (
    dainoReadBooleanFlag(dainoStoredFlag('daino.useMockData')) ||
    window.DAINO_USE_MOCK_DATA === true
  ),
};
