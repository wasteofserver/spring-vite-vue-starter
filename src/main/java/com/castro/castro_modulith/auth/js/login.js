import '../css/login.css'

const usernameInput = document.querySelector('#username')
const passwordInput = document.querySelector('#password')
const loginForm = usernameInput?.form
const usernameCookieName = 'lastUsedUsername'

function getCookie(name) {
    const cookie = document.cookie
        .split('; ')
        .find(cookie => cookie.startsWith(`${name}=`))

    if (!cookie) {
        return ''
    }

    try {
        return decodeURIComponent(cookie.slice(name.length + 1))
    } catch {
        return ''
    }
}

if (usernameInput && passwordInput) {
    if (!usernameInput.value) {
        usernameInput.value = getCookie(usernameCookieName)
    }

    (usernameInput.value ? passwordInput : usernameInput).focus()

    loginForm?.addEventListener('submit', () => {
        const username = usernameInput.value.trim()
        if (username) {
            document.cookie = `${usernameCookieName}=${encodeURIComponent(username)}; Max-Age=31536000; Path=/; SameSite=Lax`
        }
    })
}
