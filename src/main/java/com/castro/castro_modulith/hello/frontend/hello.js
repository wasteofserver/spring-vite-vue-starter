import './hello.css';
import './table.css';

const greetButton = document.querySelector('#greet-button');
const greetingMessage = document.querySelector('#greeting-message');

console.log("on hello page");

greetButton.addEventListener('click', () => {
    greetingMessage.textContent = 'Hello from JavaScript!';
});
