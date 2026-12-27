import { createBrowserRouter } from 'react-router';
import HomePage from '../features/home/HomePage.tsx';
import SignupUsernamePage from '../features/auth/signup/SignupUsernamePage.tsx';
import SignupAccountPage from '../features/auth/signup/SignupAccountPage.tsx';
import ProtectedRoute from '../features/auth/ProtectedRoute.tsx';
import ProfileSetupPage from '../features/onboarding/ProfileSetupPage.tsx';

export const router = createBrowserRouter([
    {
        path: '/',
        element: <HomePage />,
    },
    {
        path: '/signup/username',
        element: <SignupUsernamePage />,
    },
    {
        path: '/signup',
        element: <SignupAccountPage />,
    },
    {
        element: <ProtectedRoute />,
        children: [
            {
                path: '/onboarding/profile-setup',
                element: <ProfileSetupPage />,
            },
            {
                path: '/onboarding/recovery-setup',
                element: (
                    <main className="flex h-full items-center justify-center bg-canvas text-foreground">
                        Recovery setup coming next
                    </main>
                ),
            },
        ],
    },
]);