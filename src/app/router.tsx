import { createBrowserRouter } from 'react-router';
import HomePage from "../features/home/HomePage.tsx";
import SignupUsernamePage from "../features/auth/signup/SignupUsernamePage.tsx";
import SignupAccountPage from "../features/auth/signup/SignupAccountPage.tsx";

export const router = createBrowserRouter([
    {
        path: '/',
        element: <HomePage />,
    },
    {
        path: '/signup/username',
        element: <SignupUsernamePage />,
    },
    { path: '/signup', element: <SignupAccountPage /> },
    {
        path: '/onboarding/profile-setup',
        element: (
            <main className="flex h-full items-center justify-center bg-canvas text-foreground">
                Profile setup coming next
            </main>
        ),
    },
]);