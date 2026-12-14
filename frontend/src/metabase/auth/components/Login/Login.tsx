import React, { useEffect } from "react";
import { t } from "ttag";
import AuthLayout from "../../containers/AuthLayout";
import { AuthProvider } from "../../types";
import {
  ActionList,
  ActionListItem,
  LoginPanel,
  LoginTitle,
} from "./Login.styled";

export interface LoginProps {
  providers: AuthProvider[];
  providerName?: string;
  redirectUrl?: string;
}

const Login = ({
  providers,
  providerName,
  redirectUrl,
}: LoginProps): JSX.Element => {
  const selection = getSelectedProvider(providers, providerName);

  // Sign-in happens on the hosted HTI login page (login-ci.hti.app in dev, login.hti.app in prod). The server
  // picks the page for its environment and handles the callback (api/session/hti_auth_session).
  useEffect(() => {
    window.location.replace("api/session/hti_login");
  }, []);

  return (
    <>
      {/*<AuthLayout>*/}
      {/*  <LoginTitle>{t`Sign in to Metabase`}</LoginTitle>*/}
      {/*  {selection && selection.Panel && (*/}
      {/*    <LoginPanel>*/}
      {/*      <selection.Panel redirectUrl={redirectUrl} />*/}
      {/*    </LoginPanel>*/}
      {/*  )}*/}
      {/*  {!selection && (*/}
      {/*    <ActionList>*/}
      {/*      {providers.map(provider => (*/}
      {/*        <ActionListItem key={provider.name}>*/}
      {/*          <provider.Button isCard={true} redirectUrl={redirectUrl} />*/}
      {/*        </ActionListItem>*/}
      {/*      ))}*/}
      {/*    </ActionList>*/}
      {/*  )}*/}
      {/*</AuthLayout>*/}
    </>
  );
};

const getSelectedProvider = (
  providers: AuthProvider[],
  providerName?: string,
): AuthProvider | undefined => {
  const provider =
    providers.length > 1
      ? providers.find(p => p.name === providerName)
      : providers[0];

  return provider?.Panel ? provider : undefined;
};

export default Login;
