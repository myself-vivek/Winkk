import { createBrowserRouter } from 'react-router';
import HomePage from '../features/home/HomePage.tsx';
import SignupUsernamePage from '../features/auth/signup/SignupUsernamePage.tsx';
import SignupAccountPage from '../features/auth/signup/SignupAccountPage.tsx';
import ProtectedRoute from '../features/auth/ProtectedRoute.tsx';
import SingleTabGuard from '../features/auth/SingleTabGuard.tsx';
import ProfileSetupPage from '../features/onboarding/ProfileSetupPage.tsx';
import RecoverySetupPage from '../features/onboarding/RecoverySetupPage.tsx';
import ChatPlaceholderPage from '../features/chat/ChatPlaceholderPage.tsx';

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
                element: <SingleTabGuard />,
                children: [
                    {
                        path: '/onboarding/profile-setup',
                        element: <ProfileSetupPage />,
                    },
                    {
                        path: '/onboarding/recovery-setup',
                        element: <RecoverySetupPage />,
                    },
                    {
                        path: '/chat',
                        element: <ChatPlaceholderPage />,
                    },
                ],
            },
        ],
    },
]);