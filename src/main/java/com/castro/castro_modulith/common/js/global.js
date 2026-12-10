import '../css/global.css';
import '../css/forms.css';
import './sidebar.js';
import './tables.js';
import {sayHello} from "./say_hello.js";


document.documentElement.classList.add('js-enabled');


sayHello("from global");
