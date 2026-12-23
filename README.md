# Pokepay Android SDK

## Document

* https://docs.pokepay.jp/guidelines/app-sdk/java.html

## Installation　（jcenter上のライブラリを使用）

ライブラリを使用するModule(appなど）の build.gradle に追記
```
dependencies{
  .....
  implementation 'jp.pocket-change.pokepay.android-sdk:pokepaylib:{Version}' // (※)
}
```

(※) `{Version}` はその時点での最新バージョンを指定する

## Installation　（コンパイルして使用）

1. プロジェクトを作成
2. File > New > ImportModuleからpokepaylibをインポート
3. setting.gradle内に追記 
```
include ':pokepaylib'
```
4. ライブラリを使用するModuleの build.gradle の dependencies内に追記
```
implementation project(':pokepaylib')
```

## Usage

```java
// SetEnv //
Pokepay.setEnv(Env.DEVELOPMENT); // or Env.SANDBOX, Env.PRODUCTION

// Input AccessToken //
Pokepay.Client client = new Pokepay.Client("ZhwMsfoAyWZMGrCAKrrofmwYHV82GkUcf3kYSZYYf1oDKVvFAPIKuefyQoc1KDVr");

// getTerminalInfo //
new Thread(new Runnable() {
    @Override
    public void run() {
        try {
            Terminal terminal = client.getTerminalInfo();
            // => Terminal(id: "45046d7f-aa33-4d26-8cb0-8971aae5a487", name: "", hardwareId: "4e5c5d18-b27f-4b32-a0e0-e8900686fe23", pushToken: nil, user: Pokepay.User(id: "4abed0cc-6431-446f-aaf5-bebc208d84c1", name: "", isMerchant: true), account: Pokepay.Account(id: "1b4533c0-651c-4e79-8444-346419b18c77", name: "", balance: -15357.0, isSuspended: false, privateMoney: Pokepay.PrivateMoney(id: "090bf006-7450-4ed9-8da1-977ea3ff332c", name: "PocketBank", organization: Pokepay.Organization(code: "pocketchange", name: "ポケットチェンジ"), maxBalance: 30000.0, expirationType: "static")))
        } catch (ProcessingError err) {
            // err is Runtime error.
            // The caller may be wrong.
            // Please check your code.
        } catch (BankRequestError err) {
            // err is mainly API Errors
            // It occurres when the status code is other than 2xx (in BankAPI, MessagingAPI)
            // err.error => pokepaylib.Responses.BankError{}
            // err.statusCode => int
        } catch (OAuthRequestError err) {
            // err is mainly API Errors
            // It occurres when the status code is other than 2xx (in OAuthAPI)
            // err.error => pokepaylib.Responses.OAuthError{}
            // err.statusCode => int
        }
    }
}).start();

// createToken //
new Thread(new Runnable() {
    @Override
    public void run() {
        Cashtray cashtray = (Cashtray)client.createToken(1, "AndroidTest cashtray");
        //like 'https://www.pokepay.jp/cashtrays/dc204118-9e3b-493c-b396-b9259ce28663'
    }
}).start();

// scanToken //
new Thread(new Runnable() {
    @Override
    public void run() {
        UserTransaction userTransaction = client.scanToken("https://www.pokepay.jp/cashtrays/dc204118-9e3b-493c-b396-b9259ce28663");
    }
}).start();
```

2. If you use Payregi please add these lines main/AndroidManifest.xml
```
<manifest xmlns:android="http://schemas.android.com/apk/res/android" ...

    <uses-permission android:name="android.permission.BLUETOOTH"/>
    <uses-permission android:name="android.permission.BLUETOOTH_ADMIN"/>
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-feature android:name="android.hardware.bluetooth" />
    <uses-feature android:name="android.hardware.bluetooth_le" android:required="true"/>

    <application ...
```

## Authorization

The SDK supports two OAuth flows:

| Flow | Class | Use it for |
|---|---|---|
| PKCE | `Pokepay.PKCEOAuthClient` | Apps. No client secret is shipped in the app. |
| Client secret | `Pokepay.OAuthClient` | Existing apps, for compatibility. It behaves as in earlier versions. |

Use PKCE for apps. Anything shipped in an APK, including a client secret, can be extracted from it, and whoever holds the secret can act as your OAuth client.

### PKCE flow

Before you start:

- Your OAuth client must be registered as a PKCE client on the Pokepay side.
- The client's redirect URI must have a scheme and a host, such as `myapp://oauth/callback`. A URI without a host, such as `com.example.app:/callback`, is rejected.
- Passing the redirect URI to `PKCEOAuthClient` is optional. If you pass it, it must equal the registered value exactly. The browser is always sent back to the registered redirect URI.
- A PKCE client cannot redeem delegation codes (`ExchangeDelegationCode`) or use token exchange (`TokenExchange`): both need a client secret.

1. Create an authorization request and open its URL in a browser, for example Custom Tabs (`androidx.browser:browser` in your app).

```java
Pokepay.PKCEOAuthClient oauthClient = new Pokepay.PKCEOAuthClient(clientId, "myapp://oauth/callback");
PKCEAuthorizationRequest authRequest = oauthClient.createAuthorizationRequest();
// or oauthClient.createAuthorizationRequest(contact), like OAuthClient.getAuthorizationUrl(contact)
new CustomTabsIntent.Builder().build().launchUrl(activity, Uri.parse(authRequest.getUrl()));
```

2. Keep the `PKCEAuthorizationRequest` until the callback arrives. The SDK does not keep it for you, and Android may kill your app's process while the user is in the browser, so it must survive process death. It is `Serializable` (for example `outState.putSerializable("authRequest", authRequest)` in `onSaveInstanceState`), or you can store its four strings and rebuild it:

```java
PKCEAuthorizationRequest authRequest = new PKCEAuthorizationRequest(
        url, state, codeVerifier, redirectUri); // values from getUrl(), getState(), getCodeVerifier(), getRedirectUri()
```

Treat the code verifier as a secret, and discard the request once the code has been exchanged.

3. Receive the redirect in an activity registered for the redirect URI, and take the authorization code from it.

```xml
<activity android:name=".OAuthCallbackActivity" android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data android:scheme="myapp" android:host="oauth" android:path="/callback" />
    </intent-filter>
</activity>
```

```java
try {
    String code = authRequest.getAuthorizationCode(getIntent().getDataString());
    // go to step 4
} catch (PKCECallbackError e) {
    switch (e.getReason()) {
        case ACCESS_DENIED:       // the user declined
        case AUTHORIZATION_ERROR: // e.getError() is the server's error, such as "invalid_request"
        case STATE_MISMATCH:      // not the answer to this request: ignore it
        case MISSING_CODE:
    }
}
```

4. Exchange the code for an access token. Network calls must not run on the main thread.

```java
new Thread(new Runnable() {
    @Override
    public void run() {
        try {
            AccessToken accessToken = oauthClient.getAccessToken(code, authRequest.getCodeVerifier());
        } catch (ProcessingError | OAuthRequestError err) {
            // err.error and err.statusCode hold the server's response for OAuthRequestError
        }
    }
}).start();
```

5. Refresh the access token when it expires.

```java
AccessToken refreshed = oauthClient.refreshAccessToken(accessToken.refresh_token);
```

### Client secret flow

1. Open Authorization URL in Web browser (like webview)

```java
Pokepay.OAuthClient oclient = new Pokepay.OAuthClient(clientId, clientSecret);
oclient.getAuthorizationUrl();
// => https://www.pokepay.jp/oauth/authorize?client_id=xxxxxxxxxxx&response_type=code
```

2. Wait for the user to authorize your app on Pokepay's Web page.
3. Browser redirects to the app with authorization code
4. Exchange the authorization code for an access token

```java
Pokepay.OAuthClient oclient = new Pokepay.OAuthClient(clientId, clientSecret);
new Thread(new Runnable() {
    @Override
    public void run() {
        AccessToken accessToken = oclient.getAccessToken(code);
    }
    // => AccessToken(accessToken: "dXX1Guh7Ze0F_s6L8mAk-t4DXxvO2wd_IwWXbQBGdNo0nkj01tYA9EKY992H_mMP", refreshToken: "XKOfCZmLuRjLggDZzDfz", tokenType: "Bearer", expiresIn: 2591999)
}).start();
```

5. Refresh the access token when it expires

```java
AccessToken refreshed = oclient.refreshAccessToken(accessToken.refresh_token);
```
