import { createBrowserRouter } from 'react-router';
import HomePage from "../features/home/HomePage.tsx";
import SignupUsernamePage from "../features/auth/signup/SignupUsernamePage.tsx";

export const router = createBrowserRouter([
    {
        path: '/',
        element: <HomePage />,
    },
    {
        path: '/signup/username',
        element: <SignupUsernamePage />,
    }
]);